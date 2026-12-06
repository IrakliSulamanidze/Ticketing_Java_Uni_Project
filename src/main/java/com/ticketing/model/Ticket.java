package com.ticketing.model;

import com.ticketing.exception.RefundNotAllowedException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "ticket_type")
public abstract class Ticket extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    private Order order;

    @ManyToOne(optional = false)
    private Event event;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    private TicketStatus status = TicketStatus.VALID;

    protected Ticket() {
    }

    protected Ticket(String code, Order order, Event event) {
        this.code = code;
        this.order = order;
        this.event = event;
    }

    public abstract BigDecimal basePrice();

    public abstract String getPlace();

    // refunding is the same for every ticket: mark it refunded, then give the place back
    public void refund() {
        if (status == TicketStatus.REFUNDED) {
            throw new RefundNotAllowedException("Ticket " + code + " was already refunded");
        }
        status = TicketStatus.REFUNDED;
        releasePlace();
    }

    // only the subclass knows what the place is, a seat or a standing spot
    protected abstract void releasePlace();

    public void applyDiscount(int percent) {
        BigDecimal full = basePrice();
        BigDecimal off = full.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        price = full.subtract(off);
    }

    public String getCode() {
        return code;
    }

    public Order getOrder() {
        return order;
    }

    public Event getEvent() {
        return event;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public TicketStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "Ticket " + code + ", " + price + " EUR, " + status;
    }
}
