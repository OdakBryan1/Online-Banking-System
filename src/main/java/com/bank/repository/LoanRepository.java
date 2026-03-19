package com.bank.repository;

import com.bank.model.Loan;
import com.bank.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByUser(User user);

    // Find loans by status (PENDING, APPROVED, REJECTED)
    List<Loan> findByStatus(String status);

}