package com.bank.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "system_accounts")
public class SystemAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String accountName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    // Getters and setters
    public Long getId() { return id; }
    public String getAccountName() { 
        return accountName; 
    }
    public void setAccountName(String accountName) { 
        this.accountName = accountName; 
    }
    public BigDecimal getBalance() { 
        return balance; 
    }
    public void setBalance(BigDecimal balance) { 
        this.balance = balance; 
    }
}