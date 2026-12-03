package com.ticketing.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

@Entity
public class Seat extends BaseEntity {

    @ManyToOne(optional = false)
    private Event event;

    @Column(nullable = false)
    private String rowLabel;

    private int number;

    @Enumerated(EnumType.STRING)
    private SeatStatus status = SeatStatus.AVAILABLE;

    // if two customers save the same seat at the same moment, the second save fails
    @Version
    private Long version;

    protected Seat() {
    }

    public Seat(Event event, String rowLabel, int number) {
        this.event = event;
        this.rowLabel = rowLabel;
        this.number = number;
    }

    public void hold() {
        status = SeatStatus.HELD;
    }

    public void sell() {
        status = SeatStatus.SOLD;
    }

    public void release() {
        status = SeatStatus.AVAILABLE;
    }

    // what people see, for example B-4
    public String getLabel() {
        return rowLabel + "-" + number;
    }

    public Event getEvent() {
        return event;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public int getNumber() {
        return number;
    }

    public SeatStatus getStatus() {
        return status;
    }
}
