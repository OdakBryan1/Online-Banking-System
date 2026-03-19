package com.bank.controller;

import com.bank.model.User;
import com.bank.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Controller
public class DepositController {

    private final UserService userService;

    public DepositController(UserService userService){
        this.userService = userService;
    }

    // Display deposit page
    @GetMapping("/deposit")
    public String showDepositForm(){
        return "deposit"; // matches deposit.html
    }

    // Handle deposit submission
    @PostMapping("/deposit")
    public String depositFunds(
            @RequestParam("amount") BigDecimal amount,
            @AuthenticationPrincipal UserDetails currentUser, // logged-in user
            Model model
    ){
        try {
            // Get the logged-in user's email
            String email = currentUser.getUsername();
            User user = userService.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

            // Deposit the amount (this now also records the transaction)
            userService.deposit(user.getId(), amount);
            
            // Refresh user to get updated balance
            User updatedUser = userService.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

            // Success message with updated balance
            model.addAttribute("message", "Deposit successful! New balance: KES" + updatedUser.getBalance());
            model.addAttribute("messageType", "success");

        } catch (Exception e) {
            // Error message
            model.addAttribute("message", "Deposit failed: " + e.getMessage());
            model.addAttribute("messageType", "error");
        }

        return "deposit";
    }

}