package com.bank.repository;

import com.bank.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;


public interface UserRepository extends JpaRepository<User, Long> {

    User findByFullName(String fullName);
    User findByEmail(String email);
    User findByAccountNumber(String accountNumber);

    Optional<User> findByAccountNumberAndNationalId(String accountNumber, String nationalId);
    
    boolean existsByNationalId(String nationalId);

    List<User> findByRole(String role);
}