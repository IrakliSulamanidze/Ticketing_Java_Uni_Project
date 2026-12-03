package com.ticketing.rule;

import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.InvalidPayoutRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayoutRuleTest {

    @Test
    void commissionAbove100IsRejected() {
        assertThrows(InvalidPayoutRuleException.class, () -> new CommissionPayoutRule(new BigDecimal("120")));
    }

    @Test
    void negativeFeeIsRejected() {
        // it is also an InvalidInputException, so the handler gives it 400
        assertThrows(InvalidInputException.class, () -> new FixedFeePayoutRule(new BigDecimal("-5")));
    }

    @Test
    void sameSalesDifferentRules() {
        PayoutRule commission = new CommissionPayoutRule(new BigDecimal("10"));
        PayoutRule fixedFee = new FixedFeePayoutRule(new BigDecimal("50.00"));

        assertEquals(new BigDecimal("225.00"), commission.payout(new BigDecimal("250.00")));
        assertEquals(new BigDecimal("200.00"), fixedFee.payout(new BigDecimal("250.00")));
        assertEquals("Commission 10%", commission.describe());
        assertEquals("Fixed fee 50.00 EUR", fixedFee.describe());
    }
}
