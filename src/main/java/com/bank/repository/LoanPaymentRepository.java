package com.bank.repository;

import com.bank.model.Loan;
import com.bank.model.LoanPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanPaymentRepository extends JpaRepository<LoanPayment, Long> {

    List<LoanPayment> findByLoan(Loan loan);

}
