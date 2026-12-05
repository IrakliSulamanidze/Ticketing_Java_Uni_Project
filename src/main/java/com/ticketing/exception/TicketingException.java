package com.ticketing.exception;

import org.springframework.http.HttpStatus;

// all our own errors extend this one, so the handler needs only one method for them
// unchecked, because spring only rolls back a transaction for unchecked exceptions
public abstract class TicketingException extends RuntimeException {

    private final HttpStatus status;

    protected TicketingException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
