package com.ticketing.service;

import com.ticketing.dto.RegisterRequest;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.model.Customer;
import com.ticketing.model.Organizer;
import com.ticketing.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registerSavesCustomerWithEncodedPassword() {
        // arrange
        RegisterRequest request = new RegisterRequest("Anna", "Anna@Example.com", "secret123");
        when(userRepository.existsByEmail("anna@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded");

        // act
        userService.register(request);

        // assert
        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(userRepository).save(saved.capture());
        assertEquals("anna@example.com", saved.getValue().getEmail());
        assertEquals("encoded", saved.getValue().getPassword());
    }

    @Test
    void registerWithTakenEmailThrows() {
        // arrange
        RegisterRequest request = new RegisterRequest("Anna", "anna@example.com", "secret123");
        when(userRepository.existsByEmail("anna@example.com")).thenReturn(true);

        // act + assert
        assertThrows(InvalidInputException.class, () -> userService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void unknownEmailThrowsNotFound() {
        // arrange
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        // act + assert
        assertThrows(NotFoundException.class, () -> userService.getByEmail("nobody@example.com"));
    }

    @Test
    void loginGetsTheRoleOfTheSubclass() {
        // arrange
        Organizer laura = new Organizer("Laura", "laura@example.com", "encoded", "ES9121000418450200051332");
        when(userRepository.findByEmail("laura@example.com")).thenReturn(Optional.of(laura));

        // act
        UserDetails details = userService.loadUserByUsername("laura@example.com");

        // assert
        assertEquals("ROLE_ORGANIZER", details.getAuthorities().iterator().next().getAuthority());
    }
}
