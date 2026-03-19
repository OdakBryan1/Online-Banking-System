package com.bank.controller;

import com.bank.model.User;
import com.bank.service.TransactionService;
import com.bank.service.UserService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Map;

@Controller
@RequestMapping("/agent")
public class AgentController {

    private final UserService userService;
    private final TransactionService transactionService;

    public AgentController(UserService userService, TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    // ==========================
    // SHOW DEPOSIT FORM
    // ==========================
    @GetMapping("/deposit")
    public String showDepositForm(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) return "redirect:/login";

        User user = userService.findByEmail(userDetails.getUsername()).orElse(null);
        if (user == null || !"AGENT".equalsIgnoreCase(user.getRole())) {
            return "redirect:/login";
        }

        return "agent_deposit"; // thymeleaf template
    }

    // ==========================
    // HANDLE DEPOSIT FORM SUBMIT
    // ==========================
    @PostMapping("/deposit")
    public String processDeposit(@AuthenticationPrincipal UserDetails userDetails,
                                 @RequestParam String accountNumber,
                                 @RequestParam String nationalId,
                                 @RequestParam BigDecimal amount,
                                 Model model) {

        if (userDetails == null) return "redirect:/login";

        User agent = userService.findByEmail(userDetails.getUsername()).orElse(null);
        if (agent == null || !"AGENT".equalsIgnoreCase(agent.getRole())) {
            return "redirect:/login";
        }

        try {
            transactionService.agentDeposit(accountNumber, nationalId, amount, agent.getEmail());
            model.addAttribute("message", "Deposit successful!");
            model.addAttribute("messageType", "success");
        } catch (Exception e) {
            model.addAttribute("message", "Deposit failed: " + e.getMessage());
            model.addAttribute("messageType", "error");
        }

        return "agent_deposit";
    }

    // ==========================
// AGENT RECEIPTS PAGE
// ==========================
@GetMapping("/receipts")
public String agentReceipts(@AuthenticationPrincipal UserDetails userDetails, 
                           @RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String type,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) String startDate,
                           @RequestParam(required = false) String endDate,
                           Model model) {

    if (userDetails == null) return "redirect:/login";

    User agent = userService.findByEmail(userDetails.getUsername()).orElse(null);
    if (agent == null || !"AGENT".equalsIgnoreCase(agent.getRole())) {
        return "redirect:/login";
    }

    // If search parameters provided, use agent-specific search; otherwise get all agent transactions
    if (keyword != null || type != null || status != null || startDate != null || endDate != null) {
        model.addAttribute("transactions", transactionService.searchAgentTransactions(
            agent, keyword, type, status, startDate, endDate));
    } else {
        model.addAttribute("transactions", transactionService.findTransactionsByAgent(agent));
    }

    return "agent_receipts"; // thymeleaf template
}

@GetMapping("/customer-details")
@ResponseBody
public ResponseEntity<?> getCustomerDetails(
        @RequestParam String accountNumber,
        @RequestParam String nationalId) {

    Optional<User> optionalUser = userService
                .findByAccountNumberAndNationalId(accountNumber, nationalId);

    if (optionalUser.isEmpty()) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "Customer not found or ID mismatch"));
    }

    User user = optionalUser.get();

    return ResponseEntity.ok(Map.of(
            "fullName", user.getFullName(),
            "accountNumber", user.getAccountNumber(),
            "nationalId", user.getNationalId()
    ));
}


}