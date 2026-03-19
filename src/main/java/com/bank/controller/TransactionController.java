package com.bank.controller;

import com.bank.model.Transaction;
import com.bank.model.User;
import com.bank.repository.TransactionRepository;
import com.bank.service.TransactionService;
import com.bank.service.UserService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Controller
public class TransactionController {

    private final TransactionService transactionService;
    private final UserService userService;
    private final TransactionRepository transactionRepository; 
    
// transaction constactor
    public TransactionController(TransactionService transactionService,
                                 UserService userService,
                                 TransactionRepository transactionRepository) {
        this.transactionService = transactionService;
        this.userService = userService;
        this.transactionRepository = transactionRepository; // Initialize
    }
    // ==========================
    // VIEW ALL TRANSACTIONS
    // ==========================
    @GetMapping("/transactions")
    // transaction method
public String getTransactions(Model model, Principal principal) {
    try {
        if (principal == null) return "redirect:/login";

        User user = userService.findByEmail(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

       List<Transaction> transactions =
        transactionRepository
        .findBySenderUserOrReceiverUserOrderByCreatedAtDesc(user, user);
        
        model.addAttribute("transactions", transactions);

        return "transactions";
    } catch (Exception e) {
        model.addAttribute("message", "Error loading transactions: " + e.getMessage());
        return "error"; // you can create a simple Thymeleaf error.html
    }
}


    // ==========================
    // SHOW TRANSFER PAGE
    // ==========================
    @GetMapping("/transfer")
    public String showTransferForm() {
        return "transfer"; // transfer.html
    }

    // ==========================
    // HANDLE TRANSFER PREVIEW
    // ==========================
    @PostMapping("/transfer/preview")  // ✅ Different path
    public String Transfer(@AuthenticationPrincipal UserDetails userDetails,
                                  @RequestParam String toAccount,
                                  @RequestParam BigDecimal amount,
                                  Model model) {

        User sender = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        User receiver = userService.findByAccountNumber(toAccount)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        // Validation
        if (sender.getAccountNumber().equals(toAccount)) {
            model.addAttribute("message", "You cannot transfer to your own account.");
            model.addAttribute("messageType", "error");
            return "transfer";
        }

        if (sender.getBalance().compareTo(amount) < 0) {
            model.addAttribute("message", "Insufficient balance.");
            model.addAttribute("messageType", "error");
            return "transfer";
        }

        // Send data to confirmation page
        model.addAttribute("toAccount", toAccount);
        model.addAttribute("receiverName", receiver.getFullName());
        model.addAttribute("amount", amount);

        return "transfer-confirm"; // NEW PAGE for confirmation
    }

    // ==========================
    // CONFIRM AND EXECUTE TRANSFER
    // ==========================
    @PostMapping("/transfer/confirm")
public String confirmTransfer(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam String toAccount,
                              @RequestParam BigDecimal amount,
                              Model model) {

    try {
        User sender = userService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        User receiver = userService.findByAccountNumber(toAccount)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        // Call transfer with Strings
        String message = transactionService.transfer(
                sender.getEmail(),       // <-- pass email
                receiver.getAccountNumber(), // <-- pass account number
                amount
        );

        model.addAttribute("message", message);
        model.addAttribute("messageType", "success");

    } catch (Exception e) {
        model.addAttribute("message", "Transfer failed: " + e.getMessage());
        model.addAttribute("messageType", "error");
    }
    return "transfer"; 
}
    
@GetMapping("/receipts")
public String viewReceipts(@AuthenticationPrincipal UserDetails currentUser,
                           Model model) {

    User user = userService.findByEmail(currentUser.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

    List<Transaction> transactions =
            transactionRepository
            .findByUserOrderByCreatedAtDesc(user);

    model.addAttribute("transactions", transactions);

    return "receipts";
}

// ==========================
// DOWNLOAD RECEIPT
// ==========================
@GetMapping("/receipt/download/{id}")
public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id,
                                               @AuthenticationPrincipal UserDetails currentUser) {
    try {
        User user = userService.findByEmail(currentUser.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        // Verify the user has access to this transaction
        boolean hasAccess = false;
        
        // Check if user is the main user
        if (transaction.getUser() != null && transaction.getUser().getId().equals(user.getId())) {
            hasAccess = true;
        }
        // Check if user is the sender
        if (transaction.getSenderUser() != null && transaction.getSenderUser().getId().equals(user.getId())) {
            hasAccess = true;
        }
        // Check if user is the receiver
        if (transaction.getReceiverUser() != null && transaction.getReceiverUser().getId().equals(user.getId())) {
            hasAccess = true;
        }
        // Check if user is the agent
        if (transaction.getAgent() != null && transaction.getAgent().getId().equals(user.getId())) {
            hasAccess = true;
        }
        
        if (!hasAccess) {
            return ResponseEntity.status(403).build();
        }

        // Generate receipt content
        StringBuilder receipt = new StringBuilder();
        receipt.append("============================================\n");
        receipt.append("           TRANSACTION RECEIPT            \n");
        receipt.append("============================================\n\n");
        receipt.append("Receipt Reference: ").append(transaction.getReferenceCode()).append("\n");
        receipt.append("Date: ").append(transaction.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm"))).append("\n");
        receipt.append("Status: ").append(transaction.getStatus()).append("\n\n");
        receipt.append("--------------------------------------------\n");
        receipt.append("TRANSACTION DETAILS\n");
        receipt.append("--------------------------------------------\n");
        receipt.append("Type: ").append(transaction.getType()).append("\n");
        receipt.append("Amount: KES ").append(transaction.getAmount()).append("\n");
        
        if (transaction.getType().name().equals("TRANSFER") || transaction.getType().name().equals("RECEIVED")) {
            receipt.append("From Account: ").append(transaction.getSenderAccount()).append("\n");
            receipt.append("To Account: ").append(transaction.getReceiverAccount()).append("\n");
            if (transaction.getSenderUser() != null) {
                receipt.append("Sender Name: ").append(transaction.getSenderUser().getFullName()).append("\n");
            }
            if (transaction.getReceiverUser() != null) {
                receipt.append("Receiver Name: ").append(transaction.getReceiverUser().getFullName()).append("\n");
            }
        } else if (transaction.getType().name().equals("DEPOSIT") || transaction.getType().name().equals("WITHDRAW")) {
            receipt.append("Your Account: ").append(transaction.getSenderAccount() != null ? transaction.getSenderAccount() : transaction.getReceiverAccount()).append("\n");
            if (transaction.getAgent() != null) {
                receipt.append("Agent: ").append(transaction.getAgent().getFullName()).append("\n");
            }
        }
        
        // Only show commission in receipt if the current user is the agent
        if (transaction.getCommission() != null && transaction.getCommission().compareTo(BigDecimal.ZERO) > 0
                && transaction.getAgent() != null && transaction.getAgent().getId().equals(user.getId())) {
            receipt.append("Commission: KES ").append(transaction.getCommission()).append("\n");
        }
        
        receipt.append("\n============================================\n");
        receipt.append("     Thank you for banking with us!        \n");
        receipt.append("============================================\n");

        byte[] receiptBytes = receipt.toString().getBytes(StandardCharsets.UTF_8);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "receipt_" + transaction.getReferenceCode() + ".txt");
        headers.setContentLength(receiptBytes.length);

        return ResponseEntity.ok().headers(headers).body(receiptBytes);

    } catch (Exception e) {
        return ResponseEntity.status(500).build();
    }
}

@GetMapping("/payments")
public String showPaymentsPage() {
    return "payments"; // Thymeleaf will render payments.html
}

@PostMapping("/payments/transfer")
@ResponseBody
public Map<String, String> transferPreview(@RequestParam String toAccount,
                                           @RequestParam BigDecimal amount,
                                           Principal principal) {
    Map<String, String> response = new HashMap<>();

    try {
        if(principal == null){
            response.put("message", "You must login");
            return response;
        }

        String msg = userService.transferFunds(principal.getName(), toAccount, amount);
        response.put("message", msg);

    } catch (Exception e) {
        response.put("message", "Error: " + e.getMessage());
    }

    return response;
}


}