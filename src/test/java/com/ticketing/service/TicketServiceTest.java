package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.exception.RefundNotAllowedException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Order;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatStatus;
import com.ticketing.model.SeatedTicket;
import com.ticketing.model.StandingTicket;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private MoneyTransactionRepository transactionRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private TicketService ticketService;

    private final Organizer laura = TestData.organizer("Laura");
    private final Customer anna = TestData.customer("Anna");

    // anna bought seat A-1 for an event that starts in the given number of days
    private Ticket annasTicket(int daysFromNow) {
        Event event = TestData.event(laura, daysFromNow);
        Order order = new Order("ORD-00001", anna, event);
        Seat seat = event.getSeats().get(0);
        seat.sell();
        Ticket ticket = new SeatedTicket("ORD-00001-1", order, seat);
        ticket.applyDiscount(0);
        order.addTicket(ticket);
        return ticket;
    }

    @Test
    void customerCancelsAndGetsRefund() {
        // arrange
        Ticket ticket = annasTicket(10);
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(ticket));

        // act
        ticketService.cancelTicket(anna, 7L);

        // assert
        assertEquals(TicketStatus.REFUNDED, ticket.getStatus());
        assertEquals(SeatStatus.AVAILABLE, ((SeatedTicket) ticket).getSeat().getStatus());
        ArgumentCaptor<MoneyTransaction> refund = ArgumentCaptor.forClass(MoneyTransaction.class);
        verify(transactionRepository).save(refund.capture());
        assertEquals(new BigDecimal("-25.00"), refund.getValue().signedAmount());
    }

    @Test
    void cannotCancelLessThan48HoursBefore() {
        // arrange
        Ticket ticket = annasTicket(1);
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(ticket));

        // act + assert
        RefundNotAllowedException e = assertThrows(RefundNotAllowedException.class, () -> ticketService.cancelTicket(anna, 7L));
        assertEquals("Tickets can only be cancelled up to 48 hours before the event", e.getMessage());
        assertEquals(TicketStatus.VALID, ticket.getStatus());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void cannotCancelSomeoneElsesTicket() {
        // arrange
        Ticket ticket = annasTicket(10);
        Customer ben = TestData.customer("Ben");
        when(ticketRepository.findById(7L)).thenReturn(Optional.of(ticket));

        // act + assert
        assertThrows(UnauthorizedActionException.class, () -> ticketService.cancelTicket(ben, 7L));
        assertEquals(TicketStatus.VALID, ticket.getStatus());
    }

    @Test
    void cancelledEventRefundsEveryValidTicket() {
        // arrange
        Ticket seated = annasTicket(10);
        Event event = seated.getEvent();
        event.reserveStanding(1);
        Ticket standing = new StandingTicket("ORD-00001-2", seated.getOrder(), event);
        standing.applyDiscount(0);
        when(ticketRepository.findByEventAndStatus(event, TicketStatus.VALID)).thenReturn(List.of(seated, standing));

        // act
        int refunded = ticketService.refundAll(event);

        // assert
        assertEquals(2, refunded);
        assertEquals(TicketStatus.REFUNDED, standing.getStatus());
        assertEquals(10, event.getStandingLeft());
        verify(transactionRepository, times(2)).save(any());
    }
}
