package com.bank.controller;

import com.bank.model.User;
import com.bank.model.Transaction;
import com.bank.service.UserService;
import com.bank.service.TransactionService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class AgentProfileController {

    private final UserService userService;
    private final TransactionService transactionService;

    public AgentProfileController(UserService userService,
                                  TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    @GetMapping("/dashboard/agent/profile")
    public String agentProfile(@AuthenticationPrincipal UserDetails userDetails,
                               @RequestParam(required = false) String search,
                               Model model) {

        // 1️⃣ Get logged-in agent
        User agent = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        model.addAttribute("agent", agent);

        // 2️⃣ Fetch agent transactions
        List<Transaction> transactions;
        if (search != null && !search.isEmpty()) {
            transactions = transactionService.findByReferenceAndAgent(search, agent);
        } else {
            transactions = transactionService.findByAgent(agent);
        }
        model.addAttribute("transactions", transactions);

        // 3️⃣ Calculate total deposits
        BigDecimal totalDeposits = transactionService.getTotalAgentDeposits(agent);
        model.addAttribute("totalDeposits", totalDeposits);

        return "agent_profile";  // Matches your Thymeleaf file
    }
}