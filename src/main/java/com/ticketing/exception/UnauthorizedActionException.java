package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedActionException extends TicketingException {

    public UnauthorizedActionException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
