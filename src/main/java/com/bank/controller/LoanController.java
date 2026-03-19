package com.bank.controller;

import com.bank.model.Loan;
import com.bank.model.LoanPayment;
import com.bank.service.LoanService;
import com.bank.service.UserService;
import com.bank.repository.LoanPaymentRepository;
import com.bank.repository.LoanRepository;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;
    private final UserService userService;
    private final LoanRepository loanRepository;
    private final LoanPaymentRepository loanPaymentRepository;

    public LoanController(LoanService loanService,
                          UserService userService,
                          LoanRepository loanRepository,
                          LoanPaymentRepository loanPaymentRepository) {
        this.loanService = loanService;
        this.userService = userService;
        this.loanRepository = loanRepository;
        this.loanPaymentRepository = loanPaymentRepository;
    }

    // ── Loan page ──────────────────────────────────────────
    @GetMapping
    public String loanPage(Authentication auth, Model model) {
        var user = userService.findByEmail(auth.getName()).get();
        model.addAttribute("loans", loanService.getUserLoans(user));
        return "loans";
    }

    // ── Apply loan ─────────────────────────────────────────
    @PostMapping("/apply")
    public String applyLoan(Authentication auth,
                            @RequestParam BigDecimal amount,
                            @RequestParam int months) {
        var user = userService.findByEmail(auth.getName()).get();
        loanService.applyLoan(user, amount, months);
        return "redirect:/loans";
    }

    // ── Loan repayment schedule ────────────────────────────
    @GetMapping("/schedule/{loanId}")
    public String viewSchedule(@PathVariable("loanId") Long id,
                               Authentication auth,
                               Model model) {

        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        // Security: only the owner may view their schedule
        if (!loan.getUser().getEmail().equals(auth.getName())) {
            return "redirect:/loans";
        }

        // EMI calculation  (monthly-reducing balance)
        BigDecimal emi = loanService.calculateEMI(
                loan.getAmount(), loan.getInterestRate(), loan.getDurationMonths());

        // Fetch actual payments to mark rows as paid
        List<LoanPayment> payments = loanPaymentRepository.findByLoan(loan);

        // Build amortisation schedule
        List<ScheduleRow> schedule = buildSchedule(loan, emi, payments);

        BigDecimal totalInterest = schedule.stream()
                .map(ScheduleRow::getInterestPart)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalEmi = emi.multiply(BigDecimal.valueOf(loan.getDurationMonths()));

        String loanDate = loan.getCreatedAt() != null
                ? loan.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                : "N/A";

        model.addAttribute("loan",          loan);
        model.addAttribute("emi",           emi);
        model.addAttribute("schedule",      schedule);
        model.addAttribute("totalInterest", totalInterest);
        model.addAttribute("totalEmi",      totalEmi);
        model.addAttribute("loanDate",      loanDate);

        return "loan_schedule";
    }

    // ── Helper: build amortisation table ──────────────────
    private List<ScheduleRow> buildSchedule(Loan loan,
                                            BigDecimal emi,
                                            List<LoanPayment> payments) {

        List<ScheduleRow> rows = new ArrayList<>();

        BigDecimal monthlyRate = loan.getInterestRate()
                .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

        BigDecimal balance = loan.getAmount();

        LocalDate startDate = loan.getCreatedAt() != null
                ? loan.getCreatedAt().toLocalDate()
                : LocalDate.now();

        for (int i = 0; i < loan.getDurationMonths(); i++) {

            // Repayment starts 3 months after loan creation (grace period)
            LocalDate dueDate = startDate.plusMonths(i + 4);

            BigDecimal interestPart  = balance.multiply(monthlyRate)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalPart = emi.subtract(interestPart)
                    .setScale(2, RoundingMode.HALF_UP);

            // Avoid negative closing balance on last instalment
            if (principalPart.compareTo(balance) > 0) {
                principalPart = balance;
            }

            BigDecimal openingBalance = balance;
            BigDecimal closingBalance = balance.subtract(principalPart)
                    .setScale(2, RoundingMode.HALF_UP);

            // Mark as paid if a payment was recorded in the window of that instalment month
            // (offset by 3-month grace period: instalment i falls in month i+4 from startDate)
            int finalI = i;
            boolean paid = payments.stream().anyMatch(p -> {
                LocalDateTime paidAt = p.getPaidAt();
                return paidAt != null &&
                       !paidAt.toLocalDate().isBefore(startDate.plusMonths(finalI + 3)) &&
                        paidAt.toLocalDate().isBefore(startDate.plusMonths(finalI + 4L).plusDays(1));
            });

            rows.add(new ScheduleRow(dueDate, openingBalance,
                    emi, principalPart, interestPart, closingBalance, paid));

            balance = closingBalance;
        }

        return rows;
    }

    // ── Inner DTO for schedule rows ────────────────────────
    public static class ScheduleRow {

        private final LocalDate  dueDate;
        private final BigDecimal openingBalance;
        private final BigDecimal emi;
        private final BigDecimal principalPart;
        private final BigDecimal interestPart;
        private final BigDecimal closingBalance;
        private final boolean    paid;

        public ScheduleRow(LocalDate dueDate,
                           BigDecimal openingBalance,
                           BigDecimal emi,
                           BigDecimal principalPart,
                           BigDecimal interestPart,
                           BigDecimal closingBalance,
                           boolean paid) {
            this.dueDate        = dueDate;
            this.openingBalance = openingBalance;
            this.emi            = emi;
            this.principalPart  = principalPart;
            this.interestPart   = interestPart;
            this.closingBalance = closingBalance;
            this.paid           = paid;
        }

        public LocalDate  getDueDate()        { return dueDate;        }
        public BigDecimal getOpeningBalance() { return openingBalance; }
        public BigDecimal getEmi()            { return emi;            }
        public BigDecimal getPrincipalPart()  { return principalPart;  }
        public BigDecimal getInterestPart()   { return interestPart;   }
        public BigDecimal getClosingBalance() { return closingBalance; }
        public boolean    getPaid()            { return paid;           }
    }
}
