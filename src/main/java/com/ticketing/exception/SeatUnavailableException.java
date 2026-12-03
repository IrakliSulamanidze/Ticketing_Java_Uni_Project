package com.ticketing.exception;

import org.springframework.http.HttpStatus;

// someone else holds or bought the seat, or there are no standing places left
public class SeatUnavailableException extends TicketingException {

    public SeatUnavailableException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
