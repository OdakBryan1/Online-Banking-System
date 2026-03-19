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
public class AirtimeController {

    private final TransactionService transactionService;
    private final UserService userService;

    public AirtimeController(TransactionService transactionService,
                             UserService userService) {
        this.transactionService = transactionService;
        this.userService = userService;
    }

    // =========================
    // SHOW AIRTIME PAGE
    // =========================
    @GetMapping("/airtime")
    public String showAirtimeForm(@AuthenticationPrincipal UserDetails userDetails,
                                  Model model) {

        User user = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("balance", user.getBalance());
        return "airtime";
    }

    // =========================
    // PROCESS AIRTIME PURCHASE
    // =========================
    @PostMapping("/airtime")
    public String buyAirtime(@RequestParam String phone,
                             @RequestParam BigDecimal amount,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {

        try {

            // 🔥 Use TransactionService (NOT UserService)
            Transaction tx = transactionService.buyAirtime(
                    userDetails.getUsername(),
                    phone,
                    amount
            );

            User updatedUser = userService.findByEmail(userDetails.getUsername()).get();

            model.addAttribute("message", "Airtime purchased successfully!");
            model.addAttribute("balance", updatedUser.getBalance());
            model.addAttribute("reference", tx.getReferenceCode());

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }

        return "airtime";
    }
}