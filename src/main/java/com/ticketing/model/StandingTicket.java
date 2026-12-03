package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("STANDING")
public class StandingTicket extends Ticket {

    protected StandingTicket() {
    }

    public StandingTicket(String code, Order order, Event event) {
        super(code, order, event);
    }

    @Override
    public BigDecimal basePrice() {
        return getEvent().getStandingPrice();
    }

    @Override
    protected void releasePlace() {
        getEvent().releaseStanding(1);
    }

    @Override
    public String getPlace() {
        return "Standing";
    }
}
