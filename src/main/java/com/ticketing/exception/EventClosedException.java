package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class EventClosedException extends TicketingException {

    public EventClosedException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
