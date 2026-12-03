package com.ticketing.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

// a customer keeps a seat for a few minutes while paying, this is the lock on the seat
@Entity
public class SeatHold extends BaseEntity {

    @ManyToOne(optional = false)
    private Customer customer;

    @ManyToOne(optional = false)
    private Seat seat;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private boolean active = true;

    // two customers taking over the same expired hold at the same time, only the first one wins
    @Version
    private Long version;

    protected SeatHold() {
    }

    public SeatHold(Customer customer, Seat seat, LocalDateTime expiresAt) {
        this.customer = customer;
        this.seat = seat;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean belongsTo(User user) {
        return customer.equals(user);
    }

    // ends the hold. if the seat was bought it stays sold, otherwise it is free again
    public void release() {
        active = false;
        if (seat.getStatus() == SeatStatus.HELD) {
            seat.release();
        }
    }

    public Customer getCustomer() {
        return customer;
    }

    public Seat getSeat() {
        return seat;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public boolean isActive() {
        return active;
    }
}
