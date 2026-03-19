package com.bank.security;

import com.bank.model.User;
import com.bank.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Find user by email
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new UsernameNotFoundException("User with email " + email + " not found");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new UsernameNotFoundException("User with email " + email + " is not active");
        }

        // Return a Spring Security User object with roles/authorities
        return new org.springframework.security.core.userdetails.User(
            user.getEmail(),              // username
            user.getPasswordHash(),       // password
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())) // default role
        );
    }
}