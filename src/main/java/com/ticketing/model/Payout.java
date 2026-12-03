package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("PAYOUT")
public class Payout extends MoneyTransaction {

    // which rule was used, for example "Commission 10%"
    private String rule;

    private String iban;

    protected Payout() {
    }

    public Payout(Event event, BigDecimal amount, String rule, String iban) {
        super(event, amount);
        this.rule = rule;
        this.iban = iban;
    }

    @Override
    public BigDecimal signedAmount() {
        return getAmount().negate();
    }

    public String getRule() {
        return rule;
    }

    public String getIban() {
        return iban;
    }
}
