package com.bank.controller;

import com.bank.model.User;
import com.bank.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class UserController {

    private final UserService userService;

    public UserController(UserService userService){
        this.userService = userService;
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model){
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute User user, Model model){
        userService.register(user);
        model.addAttribute("message", "Registration Successful!");
        return "login";
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login"; // Render the login.html template
    }

    @GetMapping("/")
    public String showLandingPage() {
        return "landing"; // Render the landing.html template
    }

}