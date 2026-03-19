package com.bank.service;

// Penalty rate applied on missed EMI: 5% of the overdue EMI amount

import com.bank.model.Loan;
import com.bank.model.LoanPayment;
import com.bank.model.User;
import com.bank.repository.LoanPaymentRepository;
import com.bank.repository.LoanRepository;
import com.bank.repository.UserRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final LoanPaymentRepository loanPaymentRepository;
    private final UserRepository userRepository;

    
    public LoanService(LoanRepository loanRepository,
                       LoanPaymentRepository loanPaymentRepository,
                       UserRepository userRepository) {

        this.loanRepository = loanRepository;
        this.loanPaymentRepository = loanPaymentRepository;
        this.userRepository = userRepository;
    }

    public List<Loan> getAllLoans() {
        return loanRepository.findAll();
    }

    public List<RepaymentRow> generateRepaymentSchedule(Loan loan) {

        BigDecimal principal = loan.getAmount();
        BigDecimal rate = loan.getInterestRate();
        int months = loan.getDurationMonths();

        BigDecimal emi = calculateEMI(principal, rate, months);

        BigDecimal remaining = principal;
        List<RepaymentRow> schedule = new ArrayList<>();

        for (int i = 0; i < months; i++) {
            BigDecimal interestPart = remaining.multiply(rate.divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP));
            BigDecimal principalPart = emi.subtract(interestPart);
            BigDecimal closingBalance = remaining.subtract(principalPart);

            boolean paid = false;
            // check if this month's payment has been made
            // Optional: integrate loanPaymentRepository to mark paid

            schedule.add(new RepaymentRow(
                i + 1,
                LocalDateTime.now().plusMonths(i + 1),
                remaining,
                emi,
                principalPart,
                interestPart,
                closingBalance,
                paid
            ));

            remaining = closingBalance;
        }

        return schedule;
    }

    // Approved loan
    public void approveLoan(Long loanId) {

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        loan.setStatus("APPROVED");

        User user = loan.getUser();

        // Credit user balance
        user.setBalance(user.getBalance().add(loan.getAmount()));

        userRepository.save(user);
        loanRepository.save(loan);
    }

    // Reject loans
    public void rejectLoan(Long loanId) {

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        loan.setStatus("REJECTED");

        loanRepository.save(loan);
    }

    // EMI Calculator
    public BigDecimal calculateEMI(BigDecimal principal, BigDecimal rate, int months) {

        BigDecimal monthlyRate = rate.divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP);

        BigDecimal numerator = principal.multiply(monthlyRate);

        // Use Math.pow for negative exponent since BigDecimal.pow() only accepts non-negative int
        double onePlusR = BigDecimal.ONE.add(monthlyRate).doubleValue();
        BigDecimal powFactor = BigDecimal.valueOf(Math.pow(onePlusR, -months));

        BigDecimal denominator = BigDecimal.ONE.subtract(powFactor);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    // Apply loan
    public void applyLoan(User user, BigDecimal amount, int months) {

        Loan loan = new Loan();
        loan.setUser(user);
        loan.setAmount(amount);
        loan.setDurationMonths(months);
        loan.setInterestRate(new BigDecimal("0.12")); // 12%
        loan.setStatus("PENDING");
        loan.setCreatedAt(LocalDateTime.now());

        loanRepository.save(loan);
    }

    // Get user loans
    public List<Loan> getUserLoans(User user){
        return loanRepository.findByUser(user);
    }

    // banks do not give loans to everyone
    public boolean checkCreditScore(User user){

        if(user.getBalance().compareTo(new BigDecimal("1000")) < 0){
            return false;
        }

        if(user.getSavingsBalance().compareTo(new BigDecimal("500")) < 0){
            return false;
        }

        return true;
    }

    /** Penalty rate applied on a missed EMI (5% of the overdue EMI). */
    private static final BigDecimal PENALTY_RATE = new BigDecimal("0.05");

    // Every month the system deducts loan repayment automatically.
    // If the user cannot pay, a 5% late-payment penalty is added to the loan.
    @Scheduled(cron = "0 0 0 1 * ?")
    public void deductMonthlyEMI(){

        List<Loan> loans = loanRepository.findByStatus("APPROVED");

        for(Loan loan : loans){

            BigDecimal emi = calculateEMI(
                    loan.getAmount(),
                    loan.getInterestRate(),
                    loan.getDurationMonths()
            );

            User user = loan.getUser();

            if(user.getBalance().compareTo(emi) >= 0){
                // Sufficient balance — deduct EMI normally
                user.setBalance(user.getBalance().subtract(emi));

                LoanPayment payment = new LoanPayment();
                payment.setLoan(loan);
                payment.setAmount(emi);
                payment.setPaidAt(LocalDateTime.now());

                loanPaymentRepository.save(payment);
                userRepository.save(user);
            } else {
                // Insufficient balance — apply 5% late-payment penalty on the missed EMI
                BigDecimal penalty = emi.multiply(PENALTY_RATE).setScale(2, java.math.RoundingMode.HALF_UP);
                BigDecimal currentPenalty = loan.getPenaltyAmount() != null ? loan.getPenaltyAmount() : BigDecimal.ZERO;
                loan.setPenaltyAmount(currentPenalty.add(penalty));
                loanRepository.save(loan);
            }

        }
    }

    // ── Inner DTO for repayment schedule rows ──────────────
    public static class RepaymentRow {
        public int month;
        public LocalDateTime dueDate;
        public BigDecimal openingBalance;
        public BigDecimal emi;
        public BigDecimal principalPart;
        public BigDecimal interestPart;
        public BigDecimal closingBalance;
        public boolean paid;

        public RepaymentRow(int month, LocalDateTime dueDate, BigDecimal openingBalance,
                            BigDecimal emi, BigDecimal principalPart, BigDecimal interestPart,
                            BigDecimal closingBalance, boolean paid){
            this.month = month;
            this.dueDate = dueDate;
            this.openingBalance = openingBalance;
            this.emi = emi;
            this.principalPart = principalPart;
            this.interestPart = interestPart;
            this.closingBalance = closingBalance;
            this.paid = paid;
        }
    }

}
