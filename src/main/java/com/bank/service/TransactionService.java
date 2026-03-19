package com.bank.service;

import com.bank.model.Transaction;
import com.bank.model.TransactionType;
import com.bank.model.User;
import com.bank.repository.TransactionRepository;
import com.bank.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collections;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {


    @Autowired
    private final TransactionRepository transactionRepository;

    @Autowired
    private final UserRepository userRepository;

    public TransactionService(TransactionRepository transactionRepository,
                              UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    public List<Transaction> findByAgent(Long agentId) {
    return transactionRepository.findByAgentIdOrderByCreatedAtDesc(agentId);
}

public BigDecimal getTotalDeposits(User user) {
    return transactionRepository.findByReceiverUserOrderByCreatedAtDesc(user).stream()
            .filter(tx -> tx.getType() == TransactionType.DEPOSIT)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
}

public BigDecimal getTotalWithdrawals(User user) {
    return transactionRepository.findBySenderUserOrderByCreatedAtDesc(user).stream()
            .filter(tx -> tx.getType() == TransactionType.WITHDRAW)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
}

public BigDecimal getTotalTransfers(User user) {
    return transactionRepository.findBySenderUserOrderByCreatedAtDesc(user).stream()
            .filter(tx -> tx.getType() == TransactionType.TRANSFER)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
}
public List<Transaction> findByUser(User user) {
    return transactionRepository.findByUserOrderByCreatedAtDesc(user);
}


// All agent transactions
public List<Transaction> findByAgent(User agent) {
    return transactionRepository
            .findByAgentOrderByCreatedAtDesc(agent);
}

// Search by reference
public List<Transaction> findByReferenceAndAgent(String ref, User agent) {
    return transactionRepository
            .findByReferenceCodeContainingAndAgent(ref, agent);
}

// Total deposits
public BigDecimal getTotalAgentDeposits(User agent) {
    BigDecimal total = transactionRepository
            .sumAgentDeposits(agent);

    return total != null ? total : BigDecimal.ZERO;
}

// Monthly deposits (for graph)
public List<Object[]> getMonthlyAgentDeposits(User agent) {
    return transactionRepository
            .getMonthlyAgentDeposits(agent);
}

public List<Transaction> findSavingsTransactions(Long userId) {
    return transactionRepository
            .findByUserIdAndTypeOrderByCreatedAtDesc(userId, "SAVINGS");
}

public List<Transaction> getSavingsTransactions(Long userId) {
    return transactionRepository.findSavingsTransactions(userId);
}

// AGENT DEPOSIT LOGICS
     @Transactional
public Transaction agentDeposit(String accountNumber,
                                String nationalId,
                                BigDecimal amount,
                                String agentEmail) {

    // Validate amount
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("Invalid deposit amount");
    }

    // Verify agent
    User agent = userRepository.findByEmail(agentEmail);
    if (agent == null || !"AGENT".equalsIgnoreCase(agent.getRole())) {
        throw new RuntimeException("Only deposit agents can perform this action");
    }

    // Check agent balance
    if (agent.getBalance().compareTo(amount) < 0) {
        throw new RuntimeException("Agent has insufficient balance");
    }

    // Verify customer
    User customer = userRepository
        .findByAccountNumberAndNationalId(accountNumber, nationalId)
        .orElseThrow(() -> new RuntimeException("Invalid account number or National ID"));

    // Deduct from agent
    agent.setBalance(agent.getBalance().subtract(amount));
    userRepository.save(agent);

    // Credit customer
    customer.setBalance(customer.getBalance().add(amount));
    userRepository.save(customer);

      // Commission and profit calculation
    BigDecimal commissionRate = new BigDecimal("0.01"); // 1%
    BigDecimal profitRate = new BigDecimal("0.005"); // 0.5%

    BigDecimal commission = amount.multiply(commissionRate);
    BigDecimal profit = amount.multiply(profitRate);

// Create transaction record
    Transaction transaction = new Transaction();
    transaction.setUser(customer);              // Main user = customer
    transaction.setAgent(agent);                // Agent who performed action
    transaction.setSenderUser(agent);           // Sender = agent
    transaction.setReceiverUser(customer);      // Receiver = customer
    transaction.setCommission(commission);
    transaction.setProfit(profit);
    transaction.setSenderAccount(agent.getAccountNumber());
    transaction.setReceiverAccount(customer.getAccountNumber());
    transaction.setType(TransactionType.DEPOSIT);
    transaction.setAmount(amount);
    transaction.setStatus("SUCCESS");
    transaction.setReferenceCode(generateReference());
    transaction.setCreatedAt(LocalDateTime.now());

    // RETURN the saved transaction
    return transactionRepository.save(transaction);
}

// Calculate total commissions for agent
public BigDecimal getTotalAgentCommissions(User agent) {
    return transactionRepository.findByAgent(agent).stream()
            .map(Transaction::getCommission)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
}

// Calculate total profits for agent
public BigDecimal getTotalAgentProfit(User agent) {
    return transactionRepository.findByAgent(agent).stream()
            .map(Transaction::getProfit)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
}

    // For monthly chart
    public List<Object[]> getMonthlyAgentProfit(User agent) {
    // Return List<Object[]> -> {monthNumber, totalProfitInMonth}
    return transactionRepository.getMonthlyAgentProfit(agent);
    }
    // ==============================
    // GET USER TRANSACTIONS
    // ==============================
    public List<Transaction> getTransactionsForUser(User user) {
    if (user == null) return Collections.emptyList();
    return transactionRepository.findBySenderUserOrReceiverUserOrAgentOrderByCreatedAtDesc(user, user, user);
    }
    // ==============================
    // FIND BY REFERENCE
    // ==============================
    public Transaction findByReference(String reference) {
        return transactionRepository.findByReferenceCode(reference);
    }

    // WITHDRAW LOGICS
    @Transactional
    public Transaction withdraw(String email, BigDecimal amount) {

    User user = userRepository.findByEmail(email);
    if (user == null) throw new RuntimeException("User not found");

    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
        throw new RuntimeException("Invalid amount");

    if (user.getBalance().compareTo(amount) < 0)
        throw new RuntimeException("Insufficient balance");

    user.setBalance(user.getBalance().subtract(amount));
    userRepository.save(user);

    Transaction tx = new Transaction();
    tx.setUser(user);
    tx.setSenderUser(user);
    tx.setReceiverUser(null);
    tx.setSenderAccount(user.getAccountNumber());
    tx.setReceiverAccount("CASH");
    tx.setAmount(amount);
    tx.setType(TransactionType.WITHDRAW);
    tx.setStatus("SUCCESS");
    tx.setReferenceCode(generateReference());
    tx.setCreatedAt(LocalDateTime.now());

    return transactionRepository.save(tx);

}

// BUY AIRTIME LOGICS
@Transactional
public Transaction buyAirtime(String email, String phone, BigDecimal amount) {

    User user = userRepository.findByEmail(email);
    if (user == null) throw new RuntimeException("User not found");

    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
        throw new RuntimeException("Invalid amount");

    if (user.getBalance().compareTo(amount) < 0)
        throw new RuntimeException("Insufficient balance");

    user.setBalance(user.getBalance().subtract(amount));
    userRepository.save(user);

    Transaction tx = new Transaction();
    tx.setUser(user);
    tx.setSenderUser(user);
    tx.setReceiverUser(null);
    tx.setSenderAccount(user.getAccountNumber());
    tx.setReceiverAccount(phone);
    tx.setAmount(amount);
    tx.setType(TransactionType.AIRTIME);
    tx.setStatus("SUCCESS");
    tx.setReferenceCode(generateReference());
    tx.setCreatedAt(LocalDateTime.now());

    return transactionRepository.save(tx);
}

// ==============================
    // TRANSFER LOGIC (FULLY WORKING)
    // ==============================
    @Transactional
public String transfer(String fromEmail, String toAccountNumber, BigDecimal amount) {

    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new RuntimeException("Invalid transfer amount");
    }

    User sender = userRepository.findByEmail(fromEmail);
    if (sender == null) throw new RuntimeException("Sender not found");

    User receiver = userRepository.findByAccountNumber(toAccountNumber);
    if (receiver == null) throw new RuntimeException("Recipient account not found");

    if (sender.getAccountNumber().equals(receiver.getAccountNumber())) {
        throw new RuntimeException("Cannot transfer to your own account");
    }

    if (sender.getBalance().compareTo(amount) < 0) {
        throw new RuntimeException("Insufficient balance");
    }

    // Deduct from sender
    sender.setBalance(sender.getBalance().subtract(amount));
    userRepository.save(sender);

    // Credit receiver
    receiver.setBalance(receiver.getBalance().add(amount));
    userRepository.save(receiver);

    // Generate reference
    String reference = generateReference();

    // =====================
    // Sender Transaction
    //======================
    Transaction tx = new Transaction();
    tx.setUser(sender);                 // Main owner = sender
    tx.setSenderUser(sender);
    tx.setReceiverUser(receiver);
    tx.setSenderAccount(sender.getAccountNumber());
    tx.setReceiverAccount(receiver.getAccountNumber());
    tx.setAmount(amount);
    tx.setType(TransactionType.TRANSFER);
    tx.setStatus("SUCCESS");
    tx.setReferenceCode(reference);
    tx.setCreatedAt(LocalDateTime.now());

    transactionRepository.save(tx);


    // =======================
    // Receiver Transaction
    // =======================
    Transaction receiverTx = new Transaction();
    receiverTx.setUser(receiver);                 // Main owner = receiver
    receiverTx.setSenderUser(sender);
    receiverTx.setReceiverUser(receiver);
    receiverTx.setSenderAccount(sender.getAccountNumber());
    receiverTx.setReceiverAccount(receiver.getAccountNumber());
    receiverTx.setAmount(amount);
    receiverTx.setType(TransactionType.RECEIVED); // RECEIVED type
    receiverTx.setStatus("SUCCESS");
    receiverTx.setReferenceCode(reference);
    receiverTx.setCreatedAt(LocalDateTime.now());
    transactionRepository.save(receiverTx);

    return "Transfer successful. Reference: " + reference;
}
    // ==============================
    // REFERENCE GENERATOR
    // ==============================
    private String generateReference() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
    

public List<Transaction> findTransactionsByAgent(User agent) {
    if (agent == null) return Collections.emptyList();
    // Assuming you have agent info in transaction (optional, if not, you can filter deposits by amount)
    // Or, if agentDeposit saves reference in Transaction, you can filter
    return transactionRepository.findByAgent(agent);
}

public List<Transaction> searchAgentTransactions(
        User agent,
        String keyword,
        String type,
        String status,
        String startDate,
        String endDate) {
    if (agent == null) return Collections.emptyList();
    return transactionRepository.searchAgentTransactions(
        agent, keyword, type, status, startDate, endDate);
}
    public List<Transaction> searchTransactions(
        String accountNumber,
        String keyword,
        String type,
        String status,
        String startDate,
        String endDate) {

    return transactionRepository.searchTransactions(
            accountNumber,
            keyword,
            type,
            status,
            startDate,
            endDate
    );
}

public BigDecimal getSavingsBalance(User user) {
    BigDecimal balance = transactionRepository.calculateSavingsBalance(user);
    return balance != null ? balance : BigDecimal.ZERO;
}

public void recordSavingsTransaction(User user,
                                     BigDecimal amount,
                                     String type) {

    Transaction tx = new Transaction();

    tx.setSenderUser(user);   // VERY IMPORTANT
    tx.setAmount(amount);
    tx.setType(TransactionType.valueOf(type));
    tx.setStatus("SUCCESS");
    tx.setCreatedAt(LocalDateTime.now());

    transactionRepository.save(tx);
}
}