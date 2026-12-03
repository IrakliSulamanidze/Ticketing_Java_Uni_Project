package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("SEATED")
public class SeatedTicket extends Ticket {

    @ManyToOne
    private Seat seat;

    protected SeatedTicket() {
    }

    public SeatedTicket(String code, Order order, Seat seat) {
        super(code, order, seat.getEvent());
        this.seat = seat;
    }

    @Override
    public BigDecimal basePrice() {
        return getEvent().getSeatPrice();
    }

    @Override
    protected void releasePlace() {
        seat.release();
    }

    @Override
    public String getPlace() {
        return "Seat " + seat.getLabel();
    }

    public Seat getSeat() {
        return seat;
    }

    @Override
    public String toString() {
        return super.toString() + ", seat " + seat.getLabel();
    }
}
