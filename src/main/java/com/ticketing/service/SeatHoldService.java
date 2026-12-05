package com.ticketing.service;

import com.ticketing.exception.HoldExpiredException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.SeatUnavailableException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatHold;
import com.ticketing.model.SeatStatus;
import com.ticketing.model.User;
import com.ticketing.repository.SeatHoldRepository;
import com.ticketing.repository.SeatRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SeatHoldService {

    public static final int HOLD_MINUTES = 10;

    private final SeatHoldRepository seatHoldRepository;
    private final SeatRepository seatRepository;
    private final EventService eventService;

    public SeatHoldService(SeatHoldRepository seatHoldRepository, SeatRepository seatRepository, EventService eventService) {
        this.seatHoldRepository = seatHoldRepository;
        this.seatRepository = seatRepository;
        this.eventService = eventService;
    }

    public List<SeatHold> holdSeats(User user, Long eventId, List<Long> seatIds) {
        Customer customer = asCustomer(user);
        Event event = eventService.getEvent(eventId);
        event.checkOnSale();

        List<SeatHold> holds = new ArrayList<>();
        for (Long seatId : seatIds) {
            Optional<Seat> found = seatRepository.findById(seatId);
            if (found.isEmpty()) {
                throw new NotFoundException("Seat " + seatId + " was not found");
            }
            Seat seat = found.get();
            if (!seat.getEvent().equals(event)) {
                throw new InvalidInputException("Seat " + seat.getLabel() + " is not part of " + event.getCode());
            }
            if (seat.getStatus() == SeatStatus.SOLD) {
                throw new SeatUnavailableException("Seat " + seat.getLabel() + " is already sold");
            }

            Optional<SeatHold> current = seatHoldRepository.findBySeatAndActiveTrue(seat);
            if (current.isPresent()) {
                SeatHold old = current.get();
                // my own hold just starts again, and an expired one can be taken over
                if (old.belongsTo(customer) || old.isExpired()) {
                    old.release();
                } else {
                    throw new SeatUnavailableException("Seat " + seat.getLabel() + " is held by another customer");
                }
            }
            seat.hold();
            SeatHold hold = new SeatHold(customer, seat, LocalDateTime.now().plusMinutes(HOLD_MINUTES));
            holds.add(seatHoldRepository.save(hold));
        }
        return holds;
    }

    public void releaseHold(User user, Long holdId) {
        Optional<SeatHold> found = seatHoldRepository.findById(holdId);
        if (found.isEmpty()) {
            throw new NotFoundException("Hold " + holdId + " was not found");
        }
        SeatHold hold = found.get();
        if (!hold.belongsTo(user)) {
            throw new UnauthorizedActionException("This hold belongs to another customer");
        }
        // an old hold from the page, the seat may already be held by someone else, so we must not free it
        if (!hold.isActive()) {
            throw new HoldExpiredException("This hold has already ended");
        }
        hold.release();
    }

    @Transactional(readOnly = true)
    public List<SeatHold> myHolds(User user) {
        return seatHoldRepository.findByCustomerAndActiveTrue(asCustomer(user));
    }

    // runs every minute by itself and frees the seats whose time is over
    @Scheduled(fixedRate = 60000)
    public void releaseExpiredHolds() {
        List<SeatHold> expired = seatHoldRepository.findByActiveTrueAndExpiresAtBefore(LocalDateTime.now());
        for (SeatHold hold : expired) {
            hold.release();
        }
    }

    private Customer asCustomer(User user) {
        if (!(user instanceof Customer)) {
            throw new UnauthorizedActionException("Only customers can hold seats");
        }
        return (Customer) user;
    }
}
