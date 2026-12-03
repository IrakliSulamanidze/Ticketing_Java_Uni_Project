package com.ticketing.service;

import com.ticketing.dto.EventRequest;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Event;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;
import com.ticketing.model.User;
import com.ticketing.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final TicketService ticketService;
    private final AuditService auditService;

    public EventService(EventRepository eventRepository, TicketService ticketService, AuditService auditService) {
        this.eventRepository = eventRepository;
        this.ticketService = ticketService;
        this.auditService = auditService;
    }

    public Event createEvent(User user, EventRequest request) {
        if (!(user instanceof Organizer)) {
            throw new UnauthorizedActionException("Only organizers can create events");
        }
        if (!request.startsAt().isAfter(LocalDateTime.now())) {
            throw new InvalidInputException("The event must start in the future");
        }
        Organizer organizer = (Organizer) user;
        String code = String.format("EVT-%04d", eventRepository.count() + 1);
        Event event = new Event(code, request.title(), request.venue(), organizer, request.startsAt(),
                request.seatPrice(), request.standingPrice(), request.standingCapacity());

        // rows are letters A, B, C... and the seats in a row start from 1
        for (int r = 0; r < request.rows(); r++) {
            String row = String.valueOf((char) ('A' + r));
            for (int n = 1; n <= request.seatsPerRow(); n++) {
                event.addSeat(new Seat(event, row, n));
            }
        }
        eventRepository.save(event);
        auditService.record(user.getEmail(), "CREATE_EVENT",
                event.getCode() + " " + event.getTitle() + " with " + event.getSeats().size() + " seats");
        return event;
    }

    @Transactional(readOnly = true)
    public List<Event> listEvents() {
        return eventRepository.findAllByOrderByStartsAtAsc();
    }

    @Transactional(readOnly = true)
    public Event getEvent(Long id) {
        Optional<Event> event = eventRepository.findById(id);
        if (event.isEmpty()) {
            throw new NotFoundException("Event " + id + " was not found");
        }
        return event.get();
    }

    public Event changePrices(User user, Long eventId, BigDecimal seatPrice, BigDecimal standingPrice) {
        Event event = getEvent(eventId);
        checkOwner(user, event);
        String before = event.getSeatPrice() + " / " + event.getStandingPrice();
        event.changePrices(seatPrice, standingPrice);
        auditService.record(user.getEmail(), "CHANGE_PRICES",
                event.getCode() + " from " + before + " to " + seatPrice + " / " + standingPrice);
        return event;
    }

    public Event cancelEvent(User user, Long eventId) {
        Event event = getEvent(eventId);
        checkOwner(user, event);
        event.cancel();
        int refunded = ticketService.refundAll(event);
        auditService.record(user.getEmail(), "CANCEL_EVENT", event.getCode() + ", " + refunded + " tickets refunded");
        return event;
    }

    // after this the admin can pay the organizer
    public Event completeEvent(User user, Long eventId) {
        Event event = getEvent(eventId);
        checkOwner(user, event);
        event.complete();
        auditService.record(user.getEmail(), "COMPLETE_EVENT", event.getCode());
        return event;
    }

    private void checkOwner(User user, Event event) {
        if (!event.isOrganizedBy(user)) {
            throw new UnauthorizedActionException("You can only change your own events");
        }
    }
}
