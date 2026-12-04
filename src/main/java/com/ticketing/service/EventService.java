package com.ticketing.service;

import com.ticketing.dto.BuyerResponse;
import com.ticketing.dto.EventRequest;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Organizer;
import com.ticketing.model.Payment;
import com.ticketing.model.Refund;
import com.ticketing.model.Seat;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.model.User;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.TicketRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final MoneyTransactionRepository transactionRepository;
    private final TicketService ticketService;
    private final AuditService auditService;
    private final NotificationSender notificationSender;

    public EventService(EventRepository eventRepository, TicketRepository ticketRepository,
                        MoneyTransactionRepository transactionRepository, TicketService ticketService,
                        AuditService auditService, NotificationSender notificationSender) {
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.transactionRepository = transactionRepository;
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

    // who bought tickets for this event, with what they paid for it and for all events of this organizer
    // refunds are taken off, so it is what they really spent
    @Transactional(readOnly = true)
    public List<BuyerResponse> buyers(User user, Long eventId) {
        Event event = getEvent(eventId);
        if (!event.isOrganizedBy(user)) {
            throw new UnauthorizedActionException("You can only see the buyers of your own events");
        }

        // the key is the email, every customer has a different one
        // linked, so customers with the same total stay in the order they bought
        Map<String, Customer> customers = new LinkedHashMap<>();
        Map<String, BigDecimal> spentOnEvent = new HashMap<>();
        Map<String, BigDecimal> spentOnAllEvents = new HashMap<>();
        for (MoneyTransaction transaction : transactionRepository.findByEventOrganizerOrderByIdAsc(event.getOrganizer())) {
            Customer customer = customerOf(transaction);
            if (customer == null) {
                continue;
            }
            String email = customer.getEmail();
            addTo(spentOnAllEvents, email, transaction.signedAmount());
            if (transaction.getEvent().equals(event)) {
                customers.put(email, customer);
                addTo(spentOnEvent, email, transaction.signedAmount());
            }
        }

        // the customers who spent the most at all events of this organizer come first
        List<BuyerResponse> result = new ArrayList<>();
        for (Customer customer : customers.values()) {
            String email = customer.getEmail();
            BuyerResponse buyer = new BuyerResponse(customer.getName(), email, spentOnEvent.get(email),
                    spentOnAllEvents.get(email));
            int i = 0;
            while (i < result.size() && result.get(i).spentOnAllEvents().compareTo(buyer.spentOnAllEvents()) >= 0) {
                i++;
            }
            result.add(i, buyer);
        }
        return result;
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

    // a payment belongs to the customer of its order and a refund to the customer of the ticket
    // a payout goes to the organizer, so it has no customer
    private Customer customerOf(MoneyTransaction transaction) {
        if (transaction instanceof Payment) {
            return ((Payment) transaction).getOrder().getCustomer();
        }
        if (transaction instanceof Refund) {
            return ((Refund) transaction).getTicket().getOrder().getCustomer();
        }
        return null;
    }

    private void addTo(Map<String, BigDecimal> sums, String email, BigDecimal amount) {
        BigDecimal before = sums.getOrDefault(email, BigDecimal.ZERO);
        sums.put(email, before.add(amount));
    }
}
