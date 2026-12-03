package com.ticketing.service;

import com.ticketing.dto.RegisterRequest;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.model.Customer;
import com.ticketing.model.User;
import com.ticketing.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // only customers can sign up, the organizers and the admin are added by us
    public Customer register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new InvalidInputException("Email " + email + " is already registered");
        }
        Customer customer = new Customer(request.name().trim(), email, passwordEncoder.encode(request.password()));
        return userRepository.save(customer);
    }

    public User getByEmail(String email) {
        Optional<User> user = userRepository.findByEmail(email.toLowerCase());
        if (user.isEmpty()) {
            throw new NotFoundException("User " + email + " was not found");
        }
        return user.get();
    }

    // spring security calls this on every login to check the email and password
    @Override
    public UserDetails loadUserByUsername(String email) {
        Optional<User> found = userRepository.findByEmail(email.toLowerCase());
        if (found.isEmpty()) {
            throw new UsernameNotFoundException("No user with email " + email);
        }
        User user = found.get();
        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();
    }
}
