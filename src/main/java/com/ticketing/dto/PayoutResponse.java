package com.ticketing.dto;

import com.ticketing.model.Payout;

import java.math.BigDecimal;

public record PayoutResponse(String event, BigDecimal amount, String rule, String iban) {

    public static PayoutResponse from(Payout payout) {
        return new PayoutResponse(payout.getEvent().getCode(), payout.getAmount(), payout.getRule(), payout.getIban());
    }
}
