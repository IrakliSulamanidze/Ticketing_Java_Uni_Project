package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.dto.BuyerResponse;
import com.ticketing.dto.EventRequest;
import com.ticketing.exception.EventClosedException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Order;
import com.ticketing.model.Organizer;
import com.ticketing.model.Payment;
import com.ticketing.model.Payout;
import com.ticketing.model.Refund;
import com.ticketing.model.StandingTicket;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private MoneyTransactionRepository transactionRepository;

    @Mock
    private TicketService ticketService;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private EventService eventService;

    private final Organizer laura = TestData.organizer("Laura");

    private EventRequest request(LocalDateTime startsAt) {
        return new EventRequest("Indie Night", "Teatro Lumen", startsAt,
                new BigDecimal("25.00"), new BigDecimal("15.00"), 50, 3, 4);
    }

    @Test
    void createEventMakesTheSeatMap() {
        // arrange
        when(eventRepository.count()).thenReturn(0L);

        // act
        Event event = eventService.createEvent(laura, request(LocalDateTime.now().plusDays(10)));

        // assert
        assertEquals("EVT-0001", event.getCode());
        assertEquals(12, event.getSeats().size());
        assertEquals("A-1", event.getSeats().get(0).getLabel());
        assertEquals("C-4", event.getSeats().get(11).getLabel());
        verify(auditService).record(eq("laura@example.com"), eq("CREATE_EVENT"), anyString());
    }

    @Test
    void customerCannotCreateEvent() {
        // arrange
        Customer anna = TestData.customer("Anna");

        // act + assert
        assertThrows(UnauthorizedActionException.class,
                () -> eventService.createEvent(anna, request(LocalDateTime.now().plusDays(10))));
    }

    @Test
    void eventInThePastIsRejected() {
        assertThrows(InvalidInputException.class,
                () -> eventService.createEvent(laura, request(LocalDateTime.now().minusDays(1))));
    }

    @Test
    void organizerChangesPricesOfOwnEvent() {
        // arrange
        Event event = TestData.event(laura, 10);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act
        eventService.changePrices(laura, 1L, new BigDecimal("30.00"), new BigDecimal("18.00"));

        // assert
        assertEquals(new BigDecimal("30.00"), event.getSeatPrice());
        assertEquals(new BigDecimal("18.00"), event.getStandingPrice());
    }

    @Test
    void otherOrganizerCannotChangePrices() {
        // arrange
        Event event = TestData.event(laura, 10);
        Organizer diego = TestData.organizer("Diego");
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act + assert
        assertThrows(UnauthorizedActionException.class,
                () -> eventService.changePrices(diego, 1L, new BigDecimal("30.00"), new BigDecimal("18.00")));
        assertEquals(new BigDecimal("25.00"), event.getSeatPrice());
    }

    @Test
    void pricesOfCompletedEventCannotChange() {
        // arrange
        Event event = TestData.event(laura, -1);
        event.complete();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act + assert
        assertThrows(EventClosedException.class,
                () -> eventService.changePrices(laura, 1L, new BigDecimal("30.00"), new BigDecimal("18.00")));
        assertEquals(new BigDecimal("25.00"), event.getSeatPrice());
    }

    @Test
    void cancellingEventRefundsTheTickets() {
        // arrange
        Event event = TestData.event(laura, 10);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(ticketService.refundAll(event)).thenReturn(3);

        // act
        eventService.cancelEvent(laura, 1L);

        // assert
        assertEquals(EventStatus.CANCELLED, event.getStatus());
        verify(ticketService).refundAll(event);
        verify(auditService).record("laura@example.com", "CANCEL_EVENT", "EVT-0001, 3 tickets refunded");
    }

    @Test
    void organizerCompletesEventAfterItStarted() {
        // arrange
        Event event = TestData.event(laura, -1);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act
        eventService.completeEvent(laura, 1L);

        // assert
        assertEquals(EventStatus.COMPLETED, event.getStatus());
    }

    @Test
    void cannotCompleteEventBeforeItStarts() {
        // arrange
        Event event = TestData.event(laura, 10);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act + assert
        assertThrows(EventClosedException.class, () -> eventService.completeEvent(laura, 1L));
        assertEquals(EventStatus.ON_SALE, event.getStatus());
    }

    @Test
    void reminderGoesOnceToEachCustomer() {
        // arrange
        Event event = TestData.event(laura, 1);
        Order annasOrder = new Order("ORD-00001", TestData.customer("Anna"), event);
        Order bensOrder = new Order("ORD-00002", TestData.customer("Ben"), event);
        Ticket first = new StandingTicket("ORD-00001-1", annasOrder, event);
        Ticket second = new StandingTicket("ORD-00001-2", annasOrder, event);
        Ticket third = new StandingTicket("ORD-00002-1", bensOrder, event);
        when(eventRepository.findByStatusAndReminderSentFalseAndStartsAtBetween(eq(EventStatus.ON_SALE), any(), any()))
                .thenReturn(List.of(event));
        when(ticketRepository.findByEventAndStatus(event, TicketStatus.VALID)).thenReturn(List.of(first, second, third));

        // act
        eventService.sendReminders();

        // assert
        verify(notificationSender).send(eq("anna@example.com"), eq("Reminder: Indie Night"), anyString());
        verify(notificationSender).send(eq("ben@example.com"), eq("Reminder: Indie Night"), anyString());
        verify(notificationSender, times(2)).send(anyString(), anyString(), anyString());
        assertTrue(event.isReminderSent());
    }

    @Test
    void buyersShowWhatEachCustomerSpentHereAndInTotal() {
        // arrange: anna and ben bought tickets for indie night, ben and carla also went to laura's jazz night
        Event indie = TestData.event(laura, 10);
        Event jazz = TestData.event(laura, -3);
        Order annasOrder = new Order("ORD-00001", TestData.customer("Anna"), indie);
        Order bensOrder = new Order("ORD-00002", TestData.customer("Ben"), indie);
        Order bensJazzOrder = new Order("ORD-00003", bensOrder.getCustomer(), jazz);
        Order carlasJazzOrder = new Order("ORD-00004", TestData.customer("Carla"), jazz);
        Ticket annasStanding = new StandingTicket("ORD-00001-2", annasOrder, indie);
        List<MoneyTransaction> transactions = new ArrayList<>();
        transactions.add(new Payment(indie, new BigDecimal("80.00"), annasOrder));
        transactions.add(new Payment(indie, new BigDecimal("50.00"), bensOrder));
        transactions.add(new Payment(jazz, new BigDecimal("100.00"), bensJazzOrder));
        transactions.add(new Payment(jazz, new BigDecimal("30.00"), carlasJazzOrder));
        // anna cancelled her standing ticket, and laura was already paid for jazz
        transactions.add(new Refund(indie, new BigDecimal("15.00"), annasStanding, "Cancelled by the customer"));
        transactions.add(new Payout(jazz, new BigDecimal("90.00"), "Commission 10%", "ES9121000418450200051332"));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(indie));
        when(transactionRepository.findByEventOrganizerOrderByIdAsc(laura)).thenReturn(transactions);

        // act
        List<BuyerResponse> buyers = eventService.buyers(laura, 1L);

        // assert: carla did not buy for indie night, and anna spent more on it than ben
        // but ben spent more on all of laura's events, so he is on top
        assertEquals(2, buyers.size());
        assertEquals("Ben", buyers.get(0).name());
        assertEquals(new BigDecimal("50.00"), buyers.get(0).spentOnEvent());
        assertEquals(new BigDecimal("150.00"), buyers.get(0).spentOnAllEvents());
        assertEquals("anna@example.com", buyers.get(1).email());
        assertEquals(new BigDecimal("65.00"), buyers.get(1).spentOnEvent());
        assertEquals(new BigDecimal("65.00"), buyers.get(1).spentOnAllEvents());
    }

    @Test
    void otherOrganizerCannotSeeTheBuyers() {
        // arrange
        Event event = TestData.event(laura, 10);
        Organizer diego = TestData.organizer("Diego");
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        // act + assert
        assertThrows(UnauthorizedActionException.class, () -> eventService.buyers(diego, 1L));
        verify(transactionRepository, never()).findByEventOrganizerOrderByIdAsc(any());
    }

    @Test
    void unknownEventGivesNotFound() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> eventService.getEvent(99L));
    }
}
