package com.ticketing.exception;

// a wrong commission or fee, it gets the 400 status from InvalidInputException
public class InvalidPayoutRuleException extends InvalidInputException {

    public InvalidPayoutRuleException(String message) {
        super(message);
    }
}
