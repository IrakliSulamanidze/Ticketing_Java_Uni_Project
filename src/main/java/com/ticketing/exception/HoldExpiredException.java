package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class HoldExpiredException extends TicketingException {

    public HoldExpiredException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
