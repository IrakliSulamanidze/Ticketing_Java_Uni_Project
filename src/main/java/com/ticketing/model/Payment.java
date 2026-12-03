package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("PAYMENT")
public class Payment extends MoneyTransaction {

    @ManyToOne
    private Order order;

    protected Payment() {
    }

    public Payment(Event event, BigDecimal amount, Order order) {
        super(event, amount);
        this.order = order;
    }

    @Override
    public BigDecimal signedAmount() {
        return getAmount();
    }

    public Order getOrder() {
        return order;
    }
}
