package com.ticketing.controller;

import com.ticketing.dto.RegisterRequest;
import com.ticketing.dto.UserResponse;
import com.ticketing.model.Customer;
import com.ticketing.model.User;
import com.ticketing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api")
public class AccountController {

    private final UserService userService;

    public AccountController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        Customer customer = userService.register(request);
        return UserResponse.from(customer);
    }

    // the pages call this after login to know which page to open
    @GetMapping("/me")
    public UserResponse me(Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return UserResponse.from(user);
    }
}
