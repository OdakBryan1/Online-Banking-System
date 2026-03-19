package com.bank.controller;

import com.bank.model.Transaction;
import com.bank.model.User;
import com.bank.service.TransactionService;
import com.bank.service.UserService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Controller
public class WithdrawController {

    private final UserService userService;
    private final TransactionService transactionService; // ✅ IMPORTANT

    public WithdrawController(UserService userService,
                              TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    // =========================
    // SHOW WITHDRAW PAGE
    // =========================
    @GetMapping("/withdraw")
    public String showWithdrawForm(@AuthenticationPrincipal UserDetails userDetails,
                                   Model model) {

        User user = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("balance", user.getBalance());
        return "withdraw";
    }

    // =========================
    // PROCESS WITHDRAW
    // =========================
    @PostMapping("/withdraw")
    public String withdraw(@RequestParam BigDecimal amount,
                           @RequestParam String pin,
                           @AuthenticationPrincipal UserDetails userDetails,
                           Model model) {

        try {

            // 🔥 Use TransactionService instead
            Transaction tx = transactionService.withdraw(
                    userDetails.getUsername(),
                    amount
            );

            User updatedUser = userService.findByEmail(userDetails.getUsername()).get();

            model.addAttribute("message", "Withdrawal successful!");
            model.addAttribute("balance", updatedUser.getBalance());
            model.addAttribute("reference", tx.getReferenceCode());

        } catch (Exception e) {

            model.addAttribute("error", e.getMessage());
        }

        return "withdraw";
    }
}