package com.ticketing.exception;

import org.springframework.http.HttpStatus;

public class RefundNotAllowedException extends TicketingException {

    public RefundNotAllowedException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
