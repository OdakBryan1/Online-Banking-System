package com.bank.controller;

import com.bank.model.User;
import com.bank.model.Transaction;
import com.bank.service.TransactionService;
import com.bank.service.UserService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class AgentProfitsController {

    private final UserService userService;
    private final TransactionService transactionService;

    public AgentProfitsController(UserService userService,
                                  TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    @GetMapping("/agent/profits")
    public String agentProfits(@AuthenticationPrincipal UserDetails userDetails,
                               Model model) {

        // 1️⃣ Get agent
        User agent = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        // 2️⃣ Get all transactions by agent
        List<Transaction> transactions = transactionService.findTransactionsByAgent(agent);

        // 3️⃣ Calculate totals
        BigDecimal totalCommissions = transactions.stream()
                .map(tx -> tx.getCommission() != null ? tx.getCommission() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalProfit = transactions.stream()
                .map(tx -> tx.getProfit() != null ? tx.getProfit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalTransactions = transactions.size();

        // 4️⃣ Monthly profit for chart
        List<Object[]> monthlyData = transactionService.getMonthlyAgentProfit(agent);

        // 5️⃣ Pass to template
        model.addAttribute("agent", agent);
        model.addAttribute("transactions", transactions);
        model.addAttribute("totalCommissions", totalCommissions);
        model.addAttribute("totalProfit", totalProfit);
        model.addAttribute("totalTransactions", totalTransactions);
        model.addAttribute("monthlyData", monthlyData);

        return "agent_profits"; // must match your HTML template
    }
}