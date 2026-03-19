package com.bank.controller;

import com.bank.model.Transaction;
import com.bank.model.TransactionType;
import com.bank.model.User;
import com.bank.repository.LoanRepository;
import com.bank.repository.TransactionRepository;
import com.bank.repository.UserRepository;
import com.bank.service.LoanService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final LoanRepository loanRepository;
    private final LoanService loanService;

    public AdminController(UserRepository userRepository,
                           TransactionRepository transactionRepository,
                           LoanRepository loanRepository,
                           LoanService loanService) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.loanRepository = loanRepository;
        this.loanService = loanService;
    }

    // ── Dashboard overview ─────────────────────────────────
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<User> users = userRepository.findAll();

        long totalUsers       = users.size();
        long activeUsers      = users.stream().filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus())).count();
        long blockedUsers     = users.stream().filter(u -> "BLOCKED".equalsIgnoreCase(u.getStatus())).count();
        long totalLoans       = loanRepository.count();
        long pendingLoans     = loanRepository.findByStatus("PENDING").size();
        long approvedLoans    = loanRepository.findByStatus("APPROVED").size();
        long totalTransactions = transactionRepository.count();

        BigDecimal totalDeposits = transactionRepository.findAll().stream()
                .filter(t -> t.getType() != null && t.getType().name().equals("DEPOSIT"))
                .map(t -> t.getAmount() != null ? t.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("totalUsers",        totalUsers);
        model.addAttribute("activeUsers",       activeUsers);
        model.addAttribute("blockedUsers",      blockedUsers);
        model.addAttribute("totalLoans",        totalLoans);
        model.addAttribute("pendingLoans",      pendingLoans);
        model.addAttribute("approvedLoans",     approvedLoans);
        model.addAttribute("totalTransactions", totalTransactions);
        model.addAttribute("totalDeposits",     totalDeposits);
        model.addAttribute("recentTransactions", transactionRepository.findAll()
                .stream().sorted((a, b) -> {
                    if (a.getCreatedAt() == null) return 1;
                    if (b.getCreatedAt() == null) return -1;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                }).limit(10).toList());

        return "admin_dashboard";
    }

    // ── All users ──────────────────────────────────────────
    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "admin_users";
    }

    // ── Block user ─────────────────────────────────────────
    @PostMapping("/users/{id}/block")
    public String blockUser(@PathVariable Long id) {
        userRepository.findById(id).ifPresent(u -> {
            u.setStatus("BLOCKED");
            userRepository.save(u);
        });
        return "redirect:/admin/users";
    }

    // ── Unblock user ───────────────────────────────────────
    @PostMapping("/users/{id}/unblock")
    public String unblockUser(@PathVariable Long id) {
        userRepository.findById(id).ifPresent(u -> {
            u.setStatus("ACTIVE");
            userRepository.save(u);
        });
        return "redirect:/admin/users";
    }

    // ── Promote user to AGENT ──────────────────────────────
    @PostMapping("/users/{id}/promote-agent")
    public String promoteToAgent(@PathVariable Long id) {
        userRepository.findById(id).ifPresent(u -> {
            u.setRole("AGENT");
            userRepository.save(u);
        });
        return "redirect:/admin/users";
    }

    // ── Demote AGENT back to CUSTOMER ─────────────────────
    @PostMapping("/users/{id}/demote-customer")
    public String demoteToCustomer(@PathVariable Long id) {
        userRepository.findById(id).ifPresent(u -> {
            u.setRole("CUSTOMER");
            userRepository.save(u);
        });
        return "redirect:/admin/users";
    }

    // ── All transactions ───────────────────────────────────
    @GetMapping("/transactions")
    public String transactions(Model model) {
        model.addAttribute("transactions", transactionRepository.findAll()
                .stream().sorted((a, b) -> {
                    if (a.getCreatedAt() == null) return 1;
                    if (b.getCreatedAt() == null) return -1;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                }).toList());
        return "admin_transactions";
    }

    // ── All loans ──────────────────────────────────────────
    @GetMapping("/loans")
    public String loans(Model model) {
        model.addAttribute("loans", loanService.getAllLoans());
        return "admin_loans";
    }

    // ── Approve loan ───────────────────────────────────────
    @PostMapping("/loans/{id}/approve")
    public String approveLoan(@PathVariable Long id) {
        loanService.approveLoan(id);
        return "redirect:/admin/loans";
    }

    // ── Reject loan ────────────────────────────────────────
    @PostMapping("/loans/{id}/reject")
    public String rejectLoan(@PathVariable Long id) {
        loanService.rejectLoan(id);
        return "redirect:/admin/loans";
    }

    // ── Show agent deposit form ─────────────────────────────
    @GetMapping("/agents/deposit")
    public String agentDepositForm(Model model,
                                   @AuthenticationPrincipal UserDetails adminUser) {
        List<User> agents = userRepository.findByRole("AGENT");
        User admin = userRepository.findByEmail(adminUser.getUsername());
        
        model.addAttribute("agents", agents);
        model.addAttribute("admin", admin);
        return "admin_agent_deposit";
    }

    // ── Process agent deposit ──────────────────────────────
    @PostMapping("/agents/deposit")
    public String agentDeposit(@AuthenticationPrincipal UserDetails adminUser,
                               @RequestParam Long agentId,
                               @RequestParam BigDecimal amount,
                               RedirectAttributes redirectAttributes) {
        
        User admin = userRepository.findByEmail(adminUser.getUsername());
        if (admin == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Admin account not found");
            return "redirect:/admin/agents/deposit";
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Amount must be positive");
            return "redirect:/admin/agents/deposit";
        }
        
        if (admin.getBalance().compareTo(amount) < 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Insufficient admin balance. Current: " + admin.getBalance());
            return "redirect:/admin/agents/deposit";
        }
        
        userRepository.findById(agentId).ifPresentOrElse(agent -> {
            // Deduct from admin
            admin.setBalance(admin.getBalance().subtract(amount));
            userRepository.save(admin);
            
            // Credit agent
            agent.setBalance(agent.getBalance().add(amount));
            userRepository.save(agent);

            // Record transaction - admin sending to agent
            Transaction tx = new Transaction();
            tx.setUser(agent);
            tx.setSenderUser(admin);
            tx.setReceiverUser(agent);
            tx.setSenderAccount(admin.getAccountNumber());
            tx.setReceiverAccount(agent.getAccountNumber());
            tx.setType(TransactionType.DEPOSIT);
            tx.setAmount(amount);
            tx.setStatus("SUCCESS");
            tx.setReferenceCode("AD" + System.currentTimeMillis());
            tx.setCreatedAt(LocalDateTime.now());
            transactionRepository.save(tx);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Deposited " + amount + " to agent " + agent.getFullName() + " successfully.");
        }, () -> redirectAttributes.addFlashAttribute("errorMessage", "Agent not found"));

        return "redirect:/admin/agents/deposit";
    }
}
