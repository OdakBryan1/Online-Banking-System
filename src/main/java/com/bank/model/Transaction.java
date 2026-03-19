package com.bank.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String senderAccount;
    private String receiverAccount;

    @Enumerated(EnumType.STRING) // store enum as string in DB
@Column(name = "type", length = 20)
private TransactionType type; // "DEPOSIT", "WITHDRAW", "TRANSFER", "AIRTIME", "PAYMENT"

    private BigDecimal amount;
    
    private String referenceCode;
    private String status; // "SUCCESS", "FAILED","PENDING"

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "agent_id")
    private User agent; // store the agent who performed deposit

    @ManyToOne
    @JoinColumn(name="sender_user_id")
    private User senderUser;
    
    @ManyToOne
    @JoinColumn(name="receiver_user_id")
    private User receiverUser;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

     @Column(nullable = false)
    private BigDecimal commission = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal profit = BigDecimal.ZERO;

    
    // Getters and Setters methods
    
    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {   // THIS FIXES ERROR 1
        this.user = user;
    }

    public User getAgent() {
    return agent;}
    
    public void setAgent(User agent) {
    this.agent = agent;
}

    public User getSenderUser() { 
        return senderUser; 
    }
    public void setSenderUser(User senderUser) { 
        this.senderUser = senderUser; 
    }

    public User getReceiverUser() { return receiverUser; }
public void setReceiverUser(User receiverUser) {
      this.receiverUser = receiverUser; }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSenderAccount() {
        return senderAccount;
    }

    public void setSenderAccount(String senderAccount) {
        this.senderAccount = senderAccount;
    }

    public String getReceiverAccount() {
        return receiverAccount;
    }

    public void setReceiverAccount(String receiverAccount) {
        this.receiverAccount = receiverAccount;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReferenceCode() {
        return referenceCode;
    }

    public void setReferenceCode(String referenceCode) {
        this.referenceCode = referenceCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
}
// Add getters & setters
public BigDecimal getCommission() { return commission; }
public void setCommission(BigDecimal commission) { 
    this.commission = commission; }

public BigDecimal getProfit() { 
    return profit; }
public void setProfit(BigDecimal profit) { 
    this.profit = profit; }
}