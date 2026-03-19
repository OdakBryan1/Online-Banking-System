package com.bank.repository;

import com.bank.model.Transaction;
import com.bank.model.TransactionType;
import com.bank.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

     // All transactions where user is sender or receiver
    @Query("""
       SELECT t FROM Transaction t
       WHERE t.senderUser = :user
          OR t.receiverUser = :user
       ORDER BY t.createdAt DESC
       """)
List<Transaction> findByUser(@Param("user") User user);

     List<Transaction> findByAgent(User agent); 

      // Transactions where user is sender
    List<Transaction> findBySenderUserOrderByCreatedAtDesc(User sender);

    // Transactions where user is receiver
    List<Transaction> findByReceiverUserOrderByCreatedAtDesc(User receiver);

    // Fetch all transactions for a user, newest first
    List<Transaction> findBySenderUserOrReceiverUserOrderByCreatedAtDesc(User sender, User receiver);

    List<Transaction> findByUserOrderByCreatedAtDesc(User user);

    List<Transaction> findByAgentIdOrderByCreatedAtDesc(Long agentId);

    // Fetch all transactions where user is sender, receiver, or agent
List<Transaction> findBySenderUserOrReceiverUserOrAgentOrderByCreatedAtDesc(
        User sender,
        User receiver,
        User agent
);
    
       // Transactions by user and type
    @Query("""
       SELECT t FROM Transaction t
       WHERE t.senderUser = :user
          OR t.receiverUser = :user
       ORDER BY t.createdAt DESC
       """)
List<Transaction> findUserTransactions(@Param("user") User user);
List<Transaction> findByUserAndType(@Param("user") User user, @Param("type") TransactionType type);

List<Transaction> findByUserIdOrderByCreatedAtDesc(Long userId);

List<Transaction> findByUserIdAndTypeOrderByCreatedAtDesc(Long userId, String type);
    
    // Find transaction by reference code
    Transaction findByReferenceCode(String referenceCode);

    // All agent transactions
List<Transaction> findByAgentOrderByCreatedAtDesc(User agent);

// Search
List<Transaction> findByReferenceCodeContainingAndAgent(String ref, User agent);

    @Query("SELECT COALESCE(SUM(t.amount),0) FROM Transaction t " +
       "WHERE t.user = :user AND t.type = 'TRANSFER'")
BigDecimal sumTransfersByUser(@Param("user") User user);

@Query("SELECT COALESCE(SUM(t.amount),0) FROM Transaction t " +
       "WHERE t.user = :user AND t.type = 'RECEIVED'")
BigDecimal sumReceivedByUser(@Param("user") User user);

    @Query("SELECT SUM(t.commission) FROM Transaction t WHERE t.agent.id = :agentId")
    BigDecimal sumAgentCommissions(@Param("agentId") Long agentId);

    @Query("SELECT SUM(t.profit) FROM Transaction t WHERE t.agent.id = :agentId")
    BigDecimal sumAgentProfits(@Param("agentId") Long agentId);

    @Query("SELECT t FROM Transaction t WHERE t.agent.id = :agentId AND t.referenceCode LIKE %:search% ORDER BY t.createdAt DESC")
    List<Transaction> searchByReference(@Param("agentId") Long agentId, @Param("search") String search);

    @Query("SELECT FUNCTION('MONTH', t.createdAt) as m, SUM(t.profit) as p " +
           "FROM Transaction t WHERE t.agent.id = :agentId GROUP BY FUNCTION('MONTH', t.createdAt)")
    List<Object[]> getMonthlyProfits(@Param("agentId") Long agentId);

    @Query("SELECT MONTH(t.createdAt) as month, SUM(t.profit) as totalProfit " +
       "FROM Transaction t " +
       "WHERE t.agent = :agent " +
       "GROUP BY MONTH(t.createdAt) " +
       "ORDER BY month")
List<Object[]> getMonthlyAgentProfit(@Param("agent") User agent);

@Query("SELECT t FROM Transaction t WHERE t.user.id = :userId AND " +
       "(t.type = 'SAVINGS_DEPOSIT' OR t.type = 'SAVINGS_WITHDRAW') " +
       "ORDER BY t.createdAt DESC")
List<Transaction> findSavingsTransactions(@Param("userId") Long userId);

@Query("""
SELECT 
COALESCE(
SUM(CASE 
    WHEN t.type = 'SAVINGS_DEPOSIT' THEN t.amount
    WHEN t.type = 'SAVINGS_WITHDRAW' THEN -t.amount
    ELSE 0
END), 0)
FROM Transaction t
WHERE t.user = :user
""")
BigDecimal calculateSavingsBalance(@Param("user") User user);
// Total deposits
@Query("SELECT SUM(t.amount) FROM Transaction t " +
       "WHERE t.agent = :agent AND t.type = 'AGENT_DEPOSIT'")
BigDecimal sumAgentDeposits(@Param("agent") User agent);

// Monthly deposits
@Query("SELECT MONTH(t.createdAt), SUM(t.amount) " +
       "FROM Transaction t " +
       "WHERE t.agent = :agent AND t.type = 'AGENT_DEPOSIT' " +
       "GROUP BY MONTH(t.createdAt)")
List<Object[]> getMonthlyAgentDeposits(@Param("agent") User agent);

    // Search query with filters
    @Query("""
        SELECT t FROM Transaction t
        WHERE (:accountNumber IS NULL OR t.senderAccount = :accountNumber OR t.receiverAccount = :accountNumber)
          AND (:keyword IS NULL OR t.referenceCode LIKE %:keyword%)
          AND (:type IS NULL OR t.type = :type)
          AND (:status IS NULL OR t.status = :status)
          AND (:startDate IS NULL OR t.createdAt >= :startDate)
          AND (:endDate IS NULL OR t.createdAt <= :endDate)
        ORDER BY t.createdAt DESC
    """)
    List<Transaction> searchTransactions(
        @Param("accountNumber") String accountNumber,
        @Param("keyword") String keyword,
        @Param("type") String type,
        @Param("status") String status,
        @Param("startDate") String startDate,
        @Param("endDate") String endDate
    );

    // Search agent transactions with filters
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.agent = :agent
          AND (:keyword IS NULL OR t.referenceCode LIKE %:keyword% OR t.user.fullName LIKE %:keyword%)
          AND (:type IS NULL OR t.type = :type)
          AND (:status IS NULL OR t.status = :status)
          AND (:startDate IS NULL OR t.createdAt >= :startDate)
          AND (:endDate IS NULL OR t.createdAt <= :endDate)
        ORDER BY t.createdAt DESC
    """)
    List<Transaction> searchAgentTransactions(
        @Param("agent") User agent,
        @Param("keyword") String keyword,
        @Param("type") String type,
        @Param("status") String status,
        @Param("startDate") String startDate,
        @Param("endDate") String endDate
    );

// Monthly totals (grouped by month)
@Query("""
SELECT MONTH(t.createdAt), SUM(t.amount)
FROM Transaction t
WHERE t.user = :user
AND t.status = 'SUCCESS'
GROUP BY MONTH(t.createdAt)
ORDER BY MONTH(t.createdAt)
""")
List<Object[]> getMonthlyTotals(@Param("user") User user);


// Category breakdown
@Query("""
SELECT t.type, SUM(t.amount)
FROM Transaction t
WHERE t.user = :user
AND t.status = 'SUCCESS'
GROUP BY t.type
""")
List<Object[]> getCategoryBreakdown(@Param("user") User user);


// Income vs Expense
@Query("""
SELECT
SUM(CASE WHEN t.type = 'DEPOSIT' THEN t.amount ELSE 0 END),
SUM(CASE WHEN t.type IN ('TRANSFER','WITHDRAW','BILL','AIRTIME') THEN t.amount ELSE 0 END)
FROM Transaction t
WHERE t.user = :user
AND t.status = 'SUCCESS'
""")
Object[] getIncomeVsExpense(@Param("user") User user);
}