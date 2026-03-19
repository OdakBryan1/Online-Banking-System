package com.bank.service;

import com.bank.model.Transaction;
import com.bank.model.TransactionType;
import com.bank.model.User;
import com.bank.repository.TransactionRepository;
import com.bank.repository.UserRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionRepository transactionRepository;
    private final Random random = new Random();

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       TransactionService transactionService,
                       TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.transactionRepository = transactionRepository;
    }

    // ===== Save user (generic) =====
    public void save(User user) {
        userRepository.save(user);
    }

    // ===== Find users =====
    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(userRepository.findByEmail(email));
    }

    public Optional<User> findByAccountNumber(String accountNumber) {
        return Optional.ofNullable(userRepository.findByAccountNumber(accountNumber));
    }

    public Optional<User> findByAccountNumberAndNationalId(String accountNumber, String nationalId) {
        return userRepository.findByAccountNumberAndNationalId(accountNumber, nationalId);
    }
    

    // ===== Register new user =====
    public User register(User user) {
        // Generate unique account number
        String accountNumber;
        do {
            accountNumber = String.format("%010d", random.nextInt(1_000_000_000));
        } while (userRepository.findByAccountNumber(accountNumber) != null);
        user.setAccountNumber(accountNumber);

        // Hash password
        user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));

        if (user.getNationalId() == null || user.getNationalId().isBlank()) {
            throw new RuntimeException("National ID is required");
        }
        if (userRepository.existsByNationalId(user.getNationalId())) {
            throw new RuntimeException("National ID already exists");
        }

        return userRepository.save(user);
    }

    // ===== Deposit =====
    public void deposit(Long userId, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Credit user's balance
        user.setBalance(user.getBalance().add(amount));
        userRepository.save(user);
        
        // Record the transaction
        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setSenderAccount("SELF");
        tx.setReceiverAccount(user.getAccountNumber());
        tx.setType(TransactionType.DEPOSIT);
        tx.setAmount(amount);
        tx.setStatus("SUCCESS");
        tx.setReferenceCode("DP" + System.currentTimeMillis());
        tx.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(tx);
    }

    // ===== Withdraw =====
    public String withdrawFunds(String email, BigDecimal amount) {
        User user = userRepository.findByEmail(email);
        if (user == null) return "User not found";
        if (amount.compareTo(BigDecimal.ZERO) <= 0) return "Amount must be > 0";
        if (user.getBalance().compareTo(amount) < 0) return "Insufficient balance";

        user.setBalance(user.getBalance().subtract(amount));
        save(user);

        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setSenderAccount(user.getAccountNumber());
        tx.setType(TransactionType.WITHDRAW);
        tx.setAmount(amount);
        tx.setStatus("SUCCESS");
        tx.setReferenceCode("WD" + System.currentTimeMillis());
        tx.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(tx);

        return "Withdrawal successful!";
    }

    // ===== Airtime purchase =====
    public String buyAirtime(String email, String phone, BigDecimal amount) {
        User user = userRepository.findByEmail(email);
        if (user == null) return "User not found";
        if (amount.compareTo(BigDecimal.ZERO) <= 0) return "Amount must be > 0";
        if (user.getBalance().compareTo(amount) < 0) return "Insufficient balance";

        user.setBalance(user.getBalance().subtract(amount));
        save(user);

        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setSenderAccount(user.getAccountNumber());
        tx.setReceiverAccount(phone);
        tx.setType(TransactionType.AIRTIME);
        tx.setAmount(amount);
        tx.setStatus("SUCCESS");
        tx.setReferenceCode("AT" + System.currentTimeMillis());
        tx.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(tx);

        return "Airtime of KES " + amount + " to " + phone + " successful!";
    }

    // ===== Transfer funds =====
    public String transferFunds(String fromEmail, String toAccountNumber, BigDecimal amount) {
        User sender = userRepository.findByEmail(fromEmail);
        User receiver = userRepository.findByAccountNumber(toAccountNumber);
        if (sender == null) return "Sender not found";
        if (receiver == null) return "Recipient not found";
        if (sender.getAccountNumber().equals(receiver.getAccountNumber()))
            return "Cannot transfer to your own account";
        if (amount.compareTo(BigDecimal.ZERO) <= 0) return "Invalid amount";
        if (sender.getBalance().compareTo(amount) < 0) return "Insufficient balance";

        sender.setBalance(sender.getBalance().subtract(amount));
        receiver.setBalance(receiver.getBalance().add(amount));

        save(sender);
        save(receiver);

        Transaction tx = new Transaction();
        tx.setUser(sender);
        tx.setSenderAccount(sender.getAccountNumber());
        tx.setReceiverAccount(receiver.getAccountNumber());
        tx.setType(TransactionType.TRANSFER);
        tx.setAmount(amount);
        tx.setStatus("SUCCESS");
        tx.setReferenceCode("TX" + System.currentTimeMillis());
        tx.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(tx);

        return "Transfer of KES " + amount + " to " + receiver.getFullName() + " successful!";
    }

    // ===========================================
// NORMAL ➜ SAVINGS
// ===========================================
public void depositToSavings(User user, BigDecimal amount) {

    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new RuntimeException("Invalid amount");
    }

    if (user.getBalance().compareTo(amount) < 0) {
        throw new RuntimeException("Insufficient normal balance");
    }

    // Move money
    user.setBalance(user.getBalance().subtract(amount));
    user.setSavingsBalance(user.getSavingsBalance().add(amount));

    userRepository.save(user);

    // RECORD TRANSACTION
    Transaction tx = new Transaction();
    tx.setUser(user);
    tx.setSenderAccount(user.getAccountNumber());
    tx.setType(TransactionType.SAVINGS_DEPOSIT);
    tx.setAmount(amount);
    tx.setStatus("SUCCESS");
    tx.setReferenceCode("SD" + System.currentTimeMillis());
    tx.setCreatedAt(LocalDateTime.now());

    transactionRepository.save(tx);
}



// ===========================================
// SAVINGS ➜ NORMAL
// ===========================================
public void withdrawToNormalAccount(User user, BigDecimal amount) {

    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new RuntimeException("Invalid amount");
    }

    if (user.getSavingsBalance().compareTo(amount) < 0) {
        throw new RuntimeException("Insufficient savings balance");
    }

    // Move money
    user.setSavingsBalance(user.getSavingsBalance().subtract(amount));
    user.setBalance(user.getBalance().add(amount));

    userRepository.save(user);

    // RECORD TRANSACTION
    Transaction tx = new Transaction();
    tx.setUser(user);
    tx.setSenderAccount(user.getAccountNumber());
    tx.setType(TransactionType.SAVINGS_WITHDRAW);
    tx.setAmount(amount);
    tx.setStatus("SUCCESS");
    tx.setReferenceCode("SW" + System.currentTimeMillis());
    tx.setCreatedAt(LocalDateTime.now());

    transactionRepository.save(tx);
}
    
public void applyMonthlyInterest(User user) {

    BigDecimal interestRate = new BigDecimal("0.05"); // 5% annually
    BigDecimal monthlyRate = interestRate.divide(new BigDecimal("12"), 4, RoundingMode.HALF_UP);

    BigDecimal interest = user.getSavingsBalance().multiply(monthlyRate);

    user.setSavingsBalance(user.getSavingsBalance().add(interest));

    userRepository.save(user);
}

public void applyMonthlyInterest() {

    List<User> users = userRepository.findAll();

    for (User user : users) {

        BigDecimal savings = user.getSavingsBalance();

        if (savings.compareTo(BigDecimal.ZERO) > 0) {

            BigDecimal monthlyRate = new BigDecimal("0.05")
                    .divide(new BigDecimal("12"), 4, RoundingMode.HALF_UP);

            BigDecimal interest = savings.multiply(monthlyRate);

            user.setSavingsBalance(savings.add(interest));
            userRepository.save(user);

            // RECORD INTEREST TRANSACTION
            Transaction tx = new Transaction();
            tx.setUser(user);
            tx.setSenderAccount("BANK");
            tx.setReceiverAccount(user.getAccountNumber());
            tx.setType(TransactionType.SAVINGS_INTEREST);
            tx.setAmount(interest);
            tx.setStatus("SUCCESS");
            tx.setReferenceCode("INT" + System.currentTimeMillis());
            tx.setCreatedAt(LocalDateTime.now());

            transactionRepository.save(tx);
        }
    }
}
@Scheduled(cron = "0 0 0 1 * ?") 
// Runs 1st day of every month at midnight
public void runMonthlyInterest() {
    applyMonthlyInterest();
}
}