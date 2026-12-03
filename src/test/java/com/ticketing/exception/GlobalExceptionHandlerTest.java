package com.ticketing.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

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
