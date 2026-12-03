package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("REFUND")
public class Refund extends MoneyTransaction {

    @ManyToOne
    private Ticket ticket;

    private String reason;

    protected Refund() {
    }

    public Refund(Event event, BigDecimal amount, Ticket ticket, String reason) {
        super(event, amount);
        this.ticket = ticket;
        this.reason = reason;
    }

    @Override
    public BigDecimal signedAmount() {
        return getAmount().negate();
    }

    public Ticket getTicket() {
        return ticket;
    }

    public String getReason() {
        return reason;
    }
}
