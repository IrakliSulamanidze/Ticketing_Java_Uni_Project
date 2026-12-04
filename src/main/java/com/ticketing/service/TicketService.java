package com.ticketing.service;

import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.RefundNotAllowedException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Event;
import com.ticketing.model.Refund;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.model.User;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TicketService {

    // after this the organizer cannot sell the place again in time, so no more refunds
    public static final int CANCEL_HOURS = 48;

    private final TicketRepository ticketRepository;
    private final MoneyTransactionRepository transactionRepository;
    private final AuditService auditService;
    private final NotificationSender notificationSender;

    public TicketService(TicketRepository ticketRepository, MoneyTransactionRepository transactionRepository,
                         AuditService auditService, NotificationSender notificationSender) {
        this.ticketRepository = ticketRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.notificationSender = notificationSender;
    }

    public Ticket cancelTicket(User user, Long ticketId) {
        Optional<Ticket> found = ticketRepository.findById(ticketId);
        if (found.isEmpty()) {
            throw new NotFoundException("Ticket " + ticketId + " was not found");
        }
        Ticket ticket = found.get();
        if (!ticket.getOrder().getCustomer().equals(user)) {
            throw new UnauthorizedActionException("You can only cancel your own tickets");
        }
        Event event = ticket.getEvent();
        if (LocalDateTime.now().plusHours(CANCEL_HOURS).isAfter(event.getStartsAt())) {
            throw new RefundNotAllowedException("Tickets can only be cancelled up to " + CANCEL_HOURS + " hours before the event");
        }
        ticket.refund();
        transactionRepository.save(new Refund(event, ticket.getPrice(), ticket, "Cancelled by the customer"));
        auditService.record(user.getEmail(), "CANCEL_TICKET", ticket.getCode() + ", refund " + ticket.getPrice());
        notificationSender.send(user.getEmail(), "Ticket cancelled",
                "Ticket " + ticket.getCode() + " was cancelled, " + ticket.getPrice() + " EUR will be refunded");
        return ticket;
    }

    public int refundAll(Event event) {
        List<Ticket> tickets = ticketRepository.findByEventAndStatus(event, TicketStatus.VALID);
        for (Ticket ticket : tickets) {
            ticket.refund();
            transactionRepository.save(new Refund(event, ticket.getPrice(), ticket, "Event cancelled"));
            notificationSender.send(ticket.getOrder().getCustomer().getEmail(), event.getTitle() + " was cancelled",
                    "Ticket " + ticket.getCode() + " is refunded, " + ticket.getPrice() + " EUR");
        }
        return tickets.size();
    }
}
