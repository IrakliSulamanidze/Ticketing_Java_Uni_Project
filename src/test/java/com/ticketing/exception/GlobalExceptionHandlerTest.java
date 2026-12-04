package com.ticketing.exception;

import com.ticketing.model.Seat;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void ourExceptionKeepsItsStatusAndMessage() {
        // arrange
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/events/99");

        // act
        ResponseEntity<ErrorResponse> response = handler.handleTicketing(new NotFoundException("Event 99 was not found"), request);

        // assert
        ErrorResponse body = response.getBody();
        assertEquals(404, response.getStatusCode().value());
        assertEquals(404, body.status());
        assertEquals("Not Found", body.error());
        assertEquals("Event 99 was not found", body.message());
        assertEquals("/api/events/99", body.path());
    }

    @Test
    void validationErrorSaysWhichFieldIsWrong() {
        // arrange
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        result.addError(new FieldError("request", "seatPrice", "must be greater than 0"));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/events");

        // act
        ResponseEntity<ErrorResponse> response = handler.handleValidation(new MethodArgumentNotValidException(null, result), request);

        // assert
        assertEquals(400, response.getStatusCode().value());
        assertEquals("seatPrice must be greater than 0", response.getBody().message());
    }

    @Test
    void sameSeatChangedTwiceAtOnceGives409() {
        // arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/holds");

        // act
        ResponseEntity<ErrorResponse> response = handler.handleLocking(
                new ObjectOptimisticLockingFailureException(Seat.class, 5L), request);

        // assert
        assertEquals(409, response.getStatusCode().value());
        assertEquals("Someone else changed this at the same time, please try again", response.getBody().message());
    }

    @Test
    void sameOrderCodeTwiceAtOnceGives409() {
        // arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");

        // act
        ResponseEntity<ErrorResponse> response = handler.handleDuplicate(
                new DataIntegrityViolationException("Unique index violation on ORDERS(CODE), ORD-00005"), request);

        // assert
        assertEquals(409, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("ORDERS"));
    }

    @Test
    void unexpectedErrorHidesTheDetails() {
        // arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");

        // act
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(new IllegalStateException("database password is wrong"), request);

        // assert
        assertEquals(500, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("password"));
    }
}
