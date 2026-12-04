package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.dto.EventRequest;
import com.ticketing.exception.EventClosedException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.NotFoundException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import com.ticketing.model.Order;
import com.ticketing.model.Organizer;
import com.ticketing.model.StandingTicket;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
    void unknownEventGivesNotFound() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> eventService.getEvent(99L));
    }
}
