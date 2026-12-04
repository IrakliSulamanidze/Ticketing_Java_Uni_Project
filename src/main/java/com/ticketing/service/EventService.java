package com.ticketing.service;

import com.ticketing.dto.EventRequest;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.model.User;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.TicketRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final AuditService auditService;
    private final NotificationSender notificationSender;

    public EventService(EventRepository eventRepository, TicketRepository ticketRepository, TicketService ticketService,
                        AuditService auditService, NotificationSender notificationSender) {
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.auditService = auditService;
        this.notificationSender = notificationSender;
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

    // every hour (first 1 minute after the start): one reminder per customer in the last 24 hours before the event
    @Scheduled(fixedRate = 3600000, initialDelay = 60000)
    public void sendReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Event> events = eventRepository.findByStatusAndReminderSentFalseAndStartsAtBetween(
                EventStatus.ON_SALE, now, now.plusHours(24));
        for (Event event : events) {
            // a customer with 3 tickets still gets only one message
            List<String> emails = new ArrayList<>();
            for (Ticket ticket : ticketRepository.findByEventAndStatus(event, TicketStatus.VALID)) {
                String email = ticket.getOrder().getCustomer().getEmail();
                if (!emails.contains(email)) {
                    emails.add(email);
                }
            }
            for (String email : emails) {
                notificationSender.send(email, "Reminder: " + event.getTitle(),
                        event.getTitle() + " starts on " + event.getStartsAt().toLocalDate() + " at "
                                + event.getStartsAt().toLocalTime() + ", " + event.getVenue());
            }
            event.markReminderSent();
        }
    }

    private void checkOwner(User user, Event event) {
        if (!event.isOrganizedBy(user)) {
            throw new UnauthorizedActionException("You can only change your own events");
        }
    }
}
