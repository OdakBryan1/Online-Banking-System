package com.bank.repository;

import com.bank.model.SystemAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemAccountRepository extends JpaRepository<SystemAccount, Long> {

    SystemAccount findByAccountName(String accountName);
}