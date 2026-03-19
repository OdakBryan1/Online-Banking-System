package com.bank.controller;

import com.bank.model.User;
import com.bank.service.UserService;
import com.bank.service.TransactionService;
import com.bank.model.Transaction;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/savings")
public class SavingsController {

    private final UserService userService;
    private final TransactionService transactionService;   // ✅ ADD FIELD

    // ✅ Proper constructor injection
    public SavingsController(UserService userService,
                             TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;      // ✅ ASSIGN
    }

      // ==============================
    // SHOW SAVINGS PAGE
    // ==============================
    @GetMapping
public String savingsPage(@AuthenticationPrincipal UserDetails userDetails,
                          Model model) {

    if (userDetails == null) {
        return "redirect:/login";
    }

    // 1️⃣ Get logged in user FIRST
    User user = userService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

    // 2️⃣ Get savings transactions
    List<Transaction> savingsTransactions =
            transactionService.getSavingsTransactions(user.getId());

    // 3️⃣ Add everything to model
    model.addAttribute("user", user);
    model.addAttribute("savingsTransactions", savingsTransactions);

    return "saving";
}
 // ==============================
    // MOVE MONEY: NORMAL ➜ SAVINGS
    // ==============================
    @PostMapping("/deposit")
    public String depositToSavings(@AuthenticationPrincipal UserDetails userDetails,
                                   @RequestParam BigDecimal amount) {

        User user = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ Lock savings for 3 months
        user.setSavingsLockUntil(LocalDateTime.now().plusMonths(3));

        // IMPORTANT: save lock update
        userService.save(user);

        userService.depositToSavings(user, amount);

        return "redirect:/savings";
    }

    // ==============================
    // MOVE MONEY: SAVINGS ➜ NORMAL
    // ==============================
    @PostMapping("/withdraw")
    public String withdrawToNormalAccount(@AuthenticationPrincipal UserDetails userDetails,
                                          @RequestParam BigDecimal amount,
                                          org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        User user = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ SINGLE lock validation (duplicate removed)
        if (user.getSavingsLockUntil() != null &&
            LocalDateTime.now().isBefore(user.getSavingsLockUntil())) {

            redirectAttributes.addFlashAttribute("errorMessage",
                    "Savings are locked until " + user.getSavingsLockUntil());
            return "redirect:/savings";
        }

        try {
            userService.withdrawToNormalAccount(user, amount);
            redirectAttributes.addFlashAttribute("successMessage", "Withdrawal successful!");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/savings";
    }
}