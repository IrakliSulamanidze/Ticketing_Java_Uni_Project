package com.ticketing.model;

import com.ticketing.exception.EventClosedException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.SeatUnavailableException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Event extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String venue;

    @ManyToOne(optional = false)
    private Organizer organizer;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Enumerated(EnumType.STRING)
    private EventStatus status = EventStatus.ON_SALE;

    private boolean paidOut;

    // money always has 2 decimals
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal seatPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal standingPrice;

    private int standingCapacity;

    private int standingSold;

    private boolean reminderSent;

    // two people buying the last standing places at once, or two payouts at once, the second one fails here
    @Version
    private Long version;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL)
    @OrderBy("rowLabel ASC, number ASC")
    private List<Seat> seats = new ArrayList<>();

    protected Event() {
    }

    public Event(String code, String title, String venue, Organizer organizer, LocalDateTime startsAt,
                 BigDecimal seatPrice, BigDecimal standingPrice, int standingCapacity) {
        this.code = code;
        this.title = title;
        this.venue = venue;
        this.organizer = organizer;
        this.startsAt = startsAt;
        this.standingCapacity = standingCapacity;
        changePrices(seatPrice, standingPrice);
    }

    public void addSeat(Seat seat) {
        seats.add(seat);
    }

    public boolean isOrganizedBy(User user) {
        return organizer.equals(user);
    }

    // seats can only be held or bought while the event is on sale and has not started yet
    public void checkOnSale() {
        if (status != EventStatus.ON_SALE) {
            throw new EventClosedException("Event " + code + " is " + status);
        }
        if (!LocalDateTime.now().isBefore(startsAt)) {
            throw new EventClosedException("Event " + code + " has already started");
        }
    }

    public void reserveStanding(int count) {
        if (count > getStandingLeft()) {
            if (getStandingLeft() == 1) {
                throw new SeatUnavailableException("Only 1 standing place is left");
            }
            throw new SeatUnavailableException("Only " + getStandingLeft() + " standing places are left");
        }
        standingSold = standingSold + count;
    }

    public void releaseStanding(int count) {
        standingSold = standingSold - count;
    }

    public void cancel() {
        if (status != EventStatus.ON_SALE) {
            throw new EventClosedException("Event " + code + " is already " + status);
        }
        status = EventStatus.CANCELLED;
    }

    // only after it started, before that people still need their tickets
    public void complete() {
        if (status != EventStatus.ON_SALE) {
            throw new EventClosedException("Event " + code + " is already " + status);
        }
        if (LocalDateTime.now().isBefore(startsAt)) {
            throw new EventClosedException("Event " + code + " has not started yet");
        }
        status = EventStatus.COMPLETED;
    }

    public void markPaidOut() {
        paidOut = true;
    }

    public void changePrices(BigDecimal seatPrice, BigDecimal standingPrice) {
        if (seatPrice.compareTo(BigDecimal.ZERO) <= 0 || standingPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidInputException("Prices must be more than 0");
        }
        this.seatPrice = seatPrice;
        this.standingPrice = standingPrice;
    }

    public void markReminderSent() {
        reminderSent = true;
    }

    public int getSeatsLeft() {
        int left = 0;
        for (Seat seat : seats) {
            if (seat.getStatus() == SeatStatus.AVAILABLE) {
                left++;
            }
        }
        return left;
    }

    public int getStandingLeft() {
        return standingCapacity - standingSold;
    }

    public int getTicketsSold() {
        int sold = standingSold;
        for (Seat seat : seats) {
            if (seat.getStatus() == SeatStatus.SOLD) {
                sold++;
            }
        }
        return sold;
    }

    public boolean isPaidOut() {
        return paidOut;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getVenue() {
        return venue;
    }

    public Organizer getOrganizer() {
        return organizer;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public EventStatus getStatus() {
        return status;
    }

    public BigDecimal getSeatPrice() {
        return seatPrice;
    }

    public BigDecimal getStandingPrice() {
        return standingPrice;
    }

    public int getStandingCapacity() {
        return standingCapacity;
    }

    public boolean isReminderSent() {
        return reminderSent;
    }

    // read only, seats are added with addSeat()
    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }
}
