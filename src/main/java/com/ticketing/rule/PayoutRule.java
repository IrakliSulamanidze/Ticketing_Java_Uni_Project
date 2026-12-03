package com.ticketing.rule;

import java.math.BigDecimal;

// how much of the sales goes to the organizer, the admin picks a rule for each payout
public interface PayoutRule {

    BigDecimal payout(BigDecimal netSales);

    String describe();
}
