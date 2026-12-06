package com.ticketing.model;

import com.ticketing.exception.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

// any money that moves for an event: payments come in, refunds and payouts go out
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "transaction_type")
public abstract class MoneyTransaction extends BaseEntity {

    @ManyToOne(optional = false)
    private Event event;

    // always saved as a positive number, the subclass decides the sign
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    protected MoneyTransaction() {
    }

    protected MoneyTransaction(Event event, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidInputException("An amount cannot be negative");
        }
        this.event = event;
        this.amount = amount;
    }

    // + for money in and - for money out, so the balance of an event is just the sum
    public abstract BigDecimal signedAmount();

    public Event getEvent() {
        return event;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
