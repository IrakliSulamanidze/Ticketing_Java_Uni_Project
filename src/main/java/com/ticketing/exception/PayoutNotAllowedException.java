package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class PayoutNotAllowedException extends TicketingException {

    public PayoutNotAllowedException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
