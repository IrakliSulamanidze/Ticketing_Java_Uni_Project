package com.ticketing.rule;

import com.ticketing.exception.InvalidPayoutRuleException;

import java.math.BigDecimal;

// the venue keeps a fixed amount, but the organizer never gets less than 0
public class FixedFeePayoutRule implements PayoutRule {

    private final BigDecimal fee;

    public FixedFeePayoutRule(BigDecimal fee) {
        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidPayoutRuleException("The fee cannot be negative");
        }
        this.fee = fee;
    }

    @Override
    public BigDecimal payout(BigDecimal netSales) {
        BigDecimal rest = netSales.subtract(fee);
        if (rest.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return rest;
    }

    @Override
    public String describe() {
        return "Fixed fee " + fee + " EUR";
    }
}
