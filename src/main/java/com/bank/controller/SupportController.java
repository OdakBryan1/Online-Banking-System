package com.bank.controller;

import com.bank.model.User;
import com.bank.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SupportController {

    @Autowired
    private UserService userService;

    // Agent Support Page
    @GetMapping("/support")
    public String showSupportPage(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String email = auth.getName();
            User user = userService.findByEmail(email).orElse(null);
            if (user != null) {
                model.addAttribute("user", user);
            }
        }
        return "support";
    }

    @PostMapping("/support")
    public String submitSupportTicket(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String message,
            @RequestParam(required = false) String referenceCode,
            Model model) {
        
        // In a real application, you would save the ticket to a database
        // For now, we'll just show a success message
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String email = auth.getName();
            User user = userService.findByEmail(email).orElse(null);
            if (user != null) {
                model.addAttribute("user", user);
            }
        }
        
        model.addAttribute("successMessage", "Your support ticket has been submitted successfully. Our team will respond within 24 hours.");
        return "support";
    }

    // User Support Page (for regular authenticated users)
    @GetMapping("/user/support")
    public String showUserSupportPage(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String email = auth.getName();
            User user = userService.findByEmail(email).orElse(null);
            if (user != null) {
                model.addAttribute("user", user);
            }
        }
        return "user_support";
    }

    @PostMapping("/user/support")
    public String submitUserSupportTicket(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String message,
            @RequestParam(required = false) String referenceCode,
            Model model) {
        
        // In a real application, you would save the ticket to a database
        // For now, we'll just show a success message
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String email = auth.getName();
            User user = userService.findByEmail(email).orElse(null);
            if (user != null) {
                model.addAttribute("user", user);
            }
        }
        
        model.addAttribute("successMessage", "Your support request has been submitted successfully. Our team will respond within 24 hours.");
        return "user_support";
    }
}
