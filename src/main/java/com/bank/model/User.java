package com.bank.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    private LocalDateTime savingsLockUntil;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name")
    private String fullName;

    @Column(unique = true)
    private String email;

    @Column(nullable = false, length = 10)
    private String pin;

    @Column(nullable = false)
    private BigDecimal savingsBalance = BigDecimal.ZERO;

    private String phone;

    @Column(nullable = false)
    private String role = "CUSTOMER"; // CUSTOMER or AGENT

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "account_number")
    private String accountNumber;

    private BigDecimal balance = BigDecimal.ZERO;

    @Column(unique = true, nullable = false)
    private String nationalId;

    private String status = "ACTIVE";

    private LocalDateTime createdAt = LocalDateTime.now();

    // Getters and Setters methods
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPin() { return pin; }
public void setPin(String pin) { this.pin = pin; }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public BigDecimal getSavingsBalance() {
    return savingsBalance;
}
    public void setSavingsBalance(BigDecimal savingsBalance) {
    this.savingsBalance = savingsBalance;
}
    public void setRole(String role) {
        this.role = role;
    }
    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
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

public String getNationalId() {
    return nationalId;
}

public void setNationalId(String nationalId) {
    this.nationalId = nationalId;
}
public LocalDateTime getSavingsLockUntil() {
    return savingsLockUntil;
}

public void setSavingsLockUntil(LocalDateTime savingsLockUntil) {
    this.savingsLockUntil = savingsLockUntil;
}
}