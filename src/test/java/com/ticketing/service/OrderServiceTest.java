package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.exception.HoldExpiredException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.SeatUnavailableException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Order;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatHold;
import com.ticketing.model.SeatStatus;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.OrderRepository;
import com.ticketing.repository.SeatHoldRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private SeatHoldRepository seatHoldRepository;

    @Mock
    private MoneyTransactionRepository transactionRepository;

    @Mock
    private EventService eventService;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private OrderService orderService;

    private final Organizer laura = TestData.organizer("Laura");
    private final Customer anna = TestData.customer("Anna");
    private Event event;

    @BeforeEach
    void setUp() {
        event = TestData.event(laura, 10);
    }

    // anna holds the first few seats of the event
    private List<SeatHold> annaHolds(int seats, int minutesLeft) {
        List<SeatHold> holds = new ArrayList<>();
        for (int i = 0; i < seats; i++) {
            Seat seat = event.getSeats().get(i);
            seat.hold();
            holds.add(new SeatHold(anna, seat, LocalDateTime.now().plusMinutes(minutesLeft)));
        }
        return holds;
    }

    @Test
    void checkoutSeatAndStandingTicket() {
        // arrange
        List<SeatHold> holds = annaHolds(1, 5);
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatHoldRepository.findByCustomerAndActiveTrue(anna)).thenReturn(holds);
        when(orderRepository.count()).thenReturn(0L);

        // act
        Order order = orderService.checkout(anna, 1L, 1);

        // assert
        assertEquals("ORD-00001", order.getCode());
        assertEquals(2, order.getTickets().size());
        assertEquals(new BigDecimal("40.00"), order.getTotal());
        assertEquals(SeatStatus.SOLD, event.getSeats().get(0).getStatus());
        assertFalse(holds.get(0).isActive());
        assertEquals(9, event.getStandingLeft());

        ArgumentCaptor<MoneyTransaction> payment = ArgumentCaptor.forClass(MoneyTransaction.class);
        verify(transactionRepository).save(payment.capture());
        assertEquals(new BigDecimal("40.00"), payment.getValue().signedAmount());
        verify(notificationSender).send(eq("anna@example.com"), eq("Your tickets for Indie Night"), anyString());
    }

    @Test
    void fiveTicketsGetTenPercentOff() {
        // arrange
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatHoldRepository.findByCustomerAndActiveTrue(anna)).thenReturn(annaHolds(3, 5));
        when(orderRepository.count()).thenReturn(0L);

        // act
        Order order = orderService.checkout(anna, 1L, 2);

        // assert
        // 3 seats at 22.50 and 2 standing at 13.50
        assertEquals(new BigDecimal("94.50"), order.getTotal());
        assertEquals(new BigDecimal("22.50"), order.getTickets().get(0).getPrice());
    }

    @Test
    void expiredHoldCannotBePaid() {
        // arrange
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatHoldRepository.findByCustomerAndActiveTrue(anna)).thenReturn(annaHolds(1, -1));

        // act + assert
        HoldExpiredException e = assertThrows(HoldExpiredException.class, () -> orderService.checkout(anna, 1L, 0));
        assertEquals("Your hold on seat A-1 has expired", e.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void notEnoughStandingPlacesLeft() {
        // arrange
        event.reserveStanding(8);
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatHoldRepository.findByCustomerAndActiveTrue(anna)).thenReturn(new ArrayList<>());

        // act + assert
        assertThrows(SeatUnavailableException.class, () -> orderService.checkout(anna, 1L, 3));
        assertEquals(2, event.getStandingLeft());
    }

    @Test
    void emptyOrderIsRejected() {
        // arrange
        when(eventService.getEvent(1L)).thenReturn(event);
        when(seatHoldRepository.findByCustomerAndActiveTrue(anna)).thenReturn(new ArrayList<>());

        // act + assert
        assertThrows(InvalidInputException.class, () -> orderService.checkout(anna, 1L, 0));
    }

    @Test
    void organizerCannotBuyTickets() {
        assertThrows(UnauthorizedActionException.class, () -> orderService.checkout(laura, 1L, 1));
    }
}
