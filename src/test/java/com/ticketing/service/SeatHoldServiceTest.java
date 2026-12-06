package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.exception.EventClosedException;
import com.ticketing.exception.HoldExpiredException;
import com.ticketing.exception.SeatUnavailableException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatHold;
import com.ticketing.model.SeatStatus;
import com.ticketing.repository.SeatHoldRepository;
import com.ticketing.repository.SeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatHoldServiceTest {

    @Mock
    private SeatHoldRepository seatHoldRepository;

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private EventService eventService;

    @InjectMocks
    private SeatHoldService seatHoldService;

    private final Organizer laura = TestData.organizer("Laura");
    private final Customer anna = TestData.customer("Anna");
    private final Customer ben = TestData.customer("Ben");
    private Event event;
    private Seat seat;

    @BeforeEach
    void setUp() {
        event = TestData.event(laura, 10);
        seat = event.getSeats().get(0);
    }

    private void givenSeat() {
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatRepository.findById(5L)).thenReturn(Optional.of(seat));
    }

    @Test
    void freeSeatIsHeldFor10Minutes() {
        // arrange
        givenSeat();
        when(seatHoldRepository.findBySeatAndActiveTrue(seat)).thenReturn(Optional.empty());

        // act
        seatHoldService.holdSeats(anna, 1L, List.of(5L));

        // assert
        ArgumentCaptor<SeatHold> saved = ArgumentCaptor.forClass(SeatHold.class);
        verify(seatHoldRepository).save(saved.capture());
        assertEquals(SeatStatus.HELD, seat.getStatus());
        assertTrue(saved.getValue().belongsTo(anna));
        assertTrue(saved.getValue().getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(9)));
        assertTrue(saved.getValue().getExpiresAt().isBefore(LocalDateTime.now().plusMinutes(11)));
    }

    @Test
    void seatHeldBySomeoneElseIsRefused() {
        // arrange
        givenSeat();
        seat.hold();
        SeatHold bensHold = new SeatHold(ben, seat, LocalDateTime.now().plusMinutes(5));
        when(seatHoldRepository.findBySeatAndActiveTrue(seat)).thenReturn(Optional.of(bensHold));

        // act + assert
        SeatUnavailableException e = assertThrows(SeatUnavailableException.class,
                () -> seatHoldService.holdSeats(anna, 1L, List.of(5L)));
        assertEquals("Seat A-1 is held by another customer", e.getMessage());
        assertTrue(bensHold.isActive());
    }

    @Test
    void soldSeatIsRefused() {
        // arrange
        givenSeat();
        seat.sell();

        // act + assert
        assertThrows(SeatUnavailableException.class, () -> seatHoldService.holdSeats(anna, 1L, List.of(5L)));
    }

    @Test
    void expiredHoldIsTakenOver() {
        // arrange
        givenSeat();
        seat.hold();
        SeatHold bensHold = new SeatHold(ben, seat, LocalDateTime.now().minusMinutes(1));
        when(seatHoldRepository.findBySeatAndActiveTrue(seat)).thenReturn(Optional.of(bensHold));

        // act
        seatHoldService.holdSeats(anna, 1L, List.of(5L));

        // assert
        assertFalse(bensHold.isActive());
        assertEquals(SeatStatus.HELD, seat.getStatus());
        verify(seatHoldRepository).save(any(SeatHold.class));
    }

    @Test
    void customerReleasesOwnHold() {
        // arrange
        seat.hold();
        SeatHold hold = new SeatHold(anna, seat, LocalDateTime.now().plusMinutes(5));
        when(seatHoldRepository.findById(3L)).thenReturn(Optional.of(hold));

        // act
        seatHoldService.releaseHold(anna, 3L);

        // assert
        assertFalse(hold.isActive());
        assertEquals(SeatStatus.AVAILABLE, seat.getStatus());
    }

    @Test
    void cannotReleaseSomeoneElsesHold() {
        // arrange
        seat.hold();
        SeatHold bensHold = new SeatHold(ben, seat, LocalDateTime.now().plusMinutes(5));
        when(seatHoldRepository.findById(3L)).thenReturn(Optional.of(bensHold));

        // act + assert
        assertThrows(UnauthorizedActionException.class, () -> seatHoldService.releaseHold(anna, 3L));
        assertEquals(SeatStatus.HELD, seat.getStatus());
    }

    @Test
    void endedHoldCannotFreeASeatSomeoneElseHolds() {
        // arrange: anna's hold ran out and ben has the seat now, but anna's page still shows her old hold
        seat.hold();
        SeatHold annasOldHold = new SeatHold(anna, seat, LocalDateTime.now().minusMinutes(1));
        annasOldHold.release();
        seat.hold();
        when(seatHoldRepository.findById(3L)).thenReturn(Optional.of(annasOldHold));

        // act + assert
        assertThrows(HoldExpiredException.class, () -> seatHoldService.releaseHold(anna, 3L));
        assertEquals(SeatStatus.HELD, seat.getStatus());
    }

    @Test
    void organizerCannotHoldSeats() {
        assertThrows(UnauthorizedActionException.class, () -> seatHoldService.holdSeats(laura, 1L, List.of(5L)));
    }

    @Test
    void cannotHoldSeatsWhenEventHasStarted() {
        // arrange
        Event started = TestData.event(laura, -1);
        when(eventService.getEvent(2L)).thenReturn(started);

        // act + assert
        assertThrows(EventClosedException.class, () -> seatHoldService.holdSeats(anna, 2L, List.of(5L)));
    }

    @Test
    void jobFreesExpiredHolds() {
        // arrange
        seat.hold();
        SeatHold expired = new SeatHold(ben, seat, LocalDateTime.now().minusMinutes(1));
        when(seatHoldRepository.findByActiveTrueAndExpiresAtBefore(any(LocalDateTime.class))).thenReturn(List.of(expired));

        // act
        seatHoldService.releaseExpiredHolds();

        // assert
        assertFalse(expired.isActive());
        assertEquals(SeatStatus.AVAILABLE, seat.getStatus());
    }
}
