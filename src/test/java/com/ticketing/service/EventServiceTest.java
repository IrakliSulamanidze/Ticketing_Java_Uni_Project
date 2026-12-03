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
import com.ticketing.model.Organizer;
import com.ticketing.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private TicketService ticketService;

    @Mock
    private AuditService auditService;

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
    void unknownEventGivesNotFound() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> eventService.getEvent(99L));
    }
}
