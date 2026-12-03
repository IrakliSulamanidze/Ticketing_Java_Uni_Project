package com.ticketing.rule;

import com.ticketing.exception.InvalidPayoutRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;

// the venue keeps a percent of the sales and the organizer gets the rest
public class CommissionPayoutRule implements PayoutRule {

    private final BigDecimal percent;

    public CommissionPayoutRule(BigDecimal percent) {
        if (percent.compareTo(BigDecimal.ZERO) < 0 || percent.compareTo(new BigDecimal("100")) > 0) {
            throw new InvalidPayoutRuleException("Commission must be between 0 and 100 percent");
        }
        this.percent = percent;
    }

    @Override
    public BigDecimal payout(BigDecimal netSales) {
        BigDecimal commission = netSales.multiply(percent).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        return netSales.subtract(commission);
    }

    @Override
    public String describe() {
        return "Commission " + percent.stripTrailingZeros().toPlainString() + "%";
    }
}
