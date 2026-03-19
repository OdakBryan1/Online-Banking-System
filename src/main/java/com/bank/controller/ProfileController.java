package com.bank.controller;

import com.bank.model.Transaction;
import com.bank.model.User;
import com.bank.service.TransactionService;
import com.bank.service.UserService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
public class ProfileController {

    private final UserService userService;
    private final TransactionService transactionService;

    public ProfileController(UserService userService,
                             TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    // =========================
    // VIEW PROFILE PAGE
    // =========================
    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal UserDetails userDetails,
                          Model model) {

        User user = userService
                .findByEmail(userDetails.getUsername())
                .orElse(null);

        if (user == null) return "redirect:/login";

        // ===== FETCH FINANCIAL STATS =====
        BigDecimal totalDeposits = transactionService.getTotalDeposits(user);
        BigDecimal totalWithdrawals = transactionService.getTotalWithdrawals(user);
        BigDecimal totalTransfers = transactionService.getTotalTransfers(user);

        // ===== MONTHLY CHART DATA =====
        List<Transaction> transactions = transactionService.getTransactionsForUser(user);

        Map<String, BigDecimal> monthlyMap = new TreeMap<>();
        transactions.forEach(tx -> {
            String month = tx.getCreatedAt().format(DateTimeFormatter.ofPattern("MM-yyyy"));
            monthlyMap.put(month, monthlyMap.getOrDefault(month, BigDecimal.ZERO).add(tx.getAmount()));
        });
       
        List<List<Object>> monthlyData = new ArrayList<>();

for (Map.Entry<String, BigDecimal> entry : monthlyMap.entrySet()) {
    List<Object> row = new ArrayList<>();
    row.add(entry.getKey());
    row.add(entry.getValue());
    monthlyData.add(row);
}

        // ===== TRANSACTION TYPE BREAKDOWN =====
        Map<String, BigDecimal> typeMap = new LinkedHashMap<>();
        transactions.forEach(tx -> {
            String type = tx.getType().name();
            typeMap.put(type, typeMap.getOrDefault(type, BigDecimal.ZERO).add(tx.getAmount()));
        });

        
        List<List<Object>> categoryData = new ArrayList<>();

for (Map.Entry<String, BigDecimal> entry : typeMap.entrySet()) {
    List<Object> row = new ArrayList<>();
    row.add(entry.getKey());
    row.add(entry.getValue());
    categoryData.add(row);
}
        // ===== MODEL ATTRIBUTES =====
        model.addAttribute("user", user);
        model.addAttribute("totalDeposits", totalDeposits);
        model.addAttribute("totalWithdrawals", totalWithdrawals);
        model.addAttribute("totalTransfers", totalTransfers);
        model.addAttribute("monthlyData", monthlyData);
        model.addAttribute("categoryData", categoryData);

        return "profile";
    }

    // =========================
    // UPDATE PROFILE
    // =========================
    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal UserDetails userDetails,
                                @RequestParam String fullName,
                                @RequestParam String phone,
                                Model model) {

        User user = userService
                .findByEmail(userDetails.getUsername())
                .orElse(null);

        if (user != null) {
            user.setFullName(fullName);
            user.setPhone(phone);

            userService.save(user); // Save updated profile
        }

        // Reload updated stats and charts
        BigDecimal totalDeposits = transactionService.getTotalDeposits(user);
        BigDecimal totalWithdrawals = transactionService.getTotalWithdrawals(user);
        BigDecimal totalTransfers = transactionService.getTotalTransfers(user);

        List<Transaction> transactions = transactionService.getTransactionsForUser(user);

        Map<String, BigDecimal> monthlyMap = new TreeMap<>();
        transactions.forEach(tx -> {
            String month = tx.getCreatedAt().format(DateTimeFormatter.ofPattern("MM-yyyy"));
            monthlyMap.put(month, monthlyMap.getOrDefault(month, BigDecimal.ZERO).add(tx.getAmount()));
        });
        List<List<Object>> monthlyData = new ArrayList<>();

for (Map.Entry<String, BigDecimal> entry : monthlyMap.entrySet()) {
    List<Object> row = new ArrayList<>();
    row.add(entry.getKey());
    row.add(entry.getValue());
    monthlyData.add(row);
}
Map<String, BigDecimal> typeMap = new LinkedHashMap<>();
        transactions.forEach(tx -> {
            String type = tx.getType().name();
            typeMap.put(type, typeMap.getOrDefault(type, BigDecimal.ZERO).add(tx.getAmount()));
        });
        List<List<Object>> categoryData = new ArrayList<>();

for (Map.Entry<String, BigDecimal> entry : typeMap.entrySet()) {
    List<Object> row = new ArrayList<>();
    row.add(entry.getKey());
    row.add(entry.getValue());
    categoryData.add(row);
}

        model.addAttribute("user", user);
        model.addAttribute("totalDeposits", totalDeposits);
        model.addAttribute("totalWithdrawals", totalWithdrawals);
        model.addAttribute("totalTransfers", totalTransfers);
        model.addAttribute("monthlyData", monthlyData);
        model.addAttribute("categoryData", categoryData);
        model.addAttribute("message", "Profile updated successfully.");
        model.addAttribute("messageType", "success");

        return "profile";
    }
}