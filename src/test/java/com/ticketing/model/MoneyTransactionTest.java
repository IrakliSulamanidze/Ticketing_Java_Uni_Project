package com.ticketing.model;

import com.ticketing.TestData;
import com.ticketing.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTransactionTest {

    private final Event event = TestData.event(TestData.organizer("Laura"), 10);

    @Test
    void paymentCountsAsMoneyIn() {
        MoneyTransaction payment = new Payment(event, new BigDecimal("40.00"), null);

        assertEquals(new BigDecimal("40.00"), payment.signedAmount());
    }

    @Test
    void refundCountsAsMoneyOut() {
        MoneyTransaction refund = new Refund(event, new BigDecimal("25.00"), null, "Cancelled by the customer");

        assertEquals(new BigDecimal("-25.00"), refund.signedAmount());
    }

    @Test
    void payoutCountsAsMoneyOut() {
        MoneyTransaction payout = new Payout(event, new BigDecimal("211.50"), "Commission 10%", "ES9121000418450200051332");

        assertEquals(new BigDecimal("-211.50"), payout.signedAmount());
    }

    @Test
    void negativeAmountIsRejected() {
        assertThrows(InvalidInputException.class, () -> new Payment(event, new BigDecimal("-1.00"), null));
    }
}
