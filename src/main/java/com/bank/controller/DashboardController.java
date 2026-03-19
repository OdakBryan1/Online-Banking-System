package com.bank.controller;

import com.bank.model.TransactionType;
import com.bank.model.User;
import com.bank.repository.TransactionRepository;
import com.bank.service.TransactionService;
import com.bank.service.UserService;
import java.util.List;
import com.bank.model.Transaction;


import java.math.BigDecimal;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final TransactionService transactionService;
    private final UserService userService;
    private final TransactionRepository transactionRepository;

    // Constructor injection: Spring will provide all 3 beans
    public DashboardController(UserService userService,
                               TransactionService transactionService,
                               TransactionRepository transactionRepository) {
        this.userService = userService;
        this.transactionService = transactionService;
        this.transactionRepository = transactionRepository;
    }

    // ==========================
    // CUSTOMER DASHBOARD
    // ==========================
    @GetMapping("/dashboard/customer")
public String customerDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {

    if (userDetails == null) {
        return "redirect:/login";
    }

    String email = userDetails.getUsername();

    User user = userService.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("User not found in DB"));

    if (!"CUSTOMER".equalsIgnoreCase(user.getRole())) {
        return "redirect:/login";
    }

    if (user.getBalance() == null) {
        user.setBalance(BigDecimal.ZERO);
    }

    model.addAttribute("user", user);

    try {
        
        model.addAttribute("transactions", transactionRepository.findByUser(user));
    } catch (Exception e) {
        System.out.println("ERROR FETCHING TRANSACTIONS: " + e.getMessage());
    }

    return "dashboard_customer";
}
    // ==========================
    // AGENT DASHBOARD
    // ==========================
    @GetMapping("/dashboard/agent")
public String agentDashboard(@AuthenticationPrincipal UserDetails userDetails,
                             Model model) {

    if (userDetails == null) return "redirect:/login";

    // Fetch agent user
    User agent = userService.findByEmail(userDetails.getUsername())
                            .orElse(null);

    if (agent == null || !"AGENT".equalsIgnoreCase(agent.getRole())) {
        return "redirect:/login";
    }

    // Fetch transactions handled by this agent
    List<Transaction> agentTransactions = transactionService.findTransactionsByAgent(agent);

    // Sum up deposits
    BigDecimal totalDeposits = agentTransactions.stream()
        .filter(t -> t.getType() == TransactionType.DEPOSIT)
        .map(Transaction::getAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    model.addAttribute("user", agent);
    model.addAttribute("totalDeposits", totalDeposits);

    return "dashboard_agent"; // Thymeleaf template
}

}