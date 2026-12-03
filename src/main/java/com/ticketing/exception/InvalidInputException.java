package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class InvalidInputException extends TicketingException {

    public InvalidInputException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
