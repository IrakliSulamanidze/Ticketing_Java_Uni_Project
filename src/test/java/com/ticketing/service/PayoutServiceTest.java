package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.dto.SummaryResponse;
import com.ticketing.exception.PayoutNotAllowedException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Admin;
import com.ticketing.model.Event;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Organizer;
import com.ticketing.model.Payment;
import com.ticketing.model.Payout;
import com.ticketing.model.Refund;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.rule.PayoutRuleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {

    @Mock
    private MoneyTransactionRepository transactionRepository;

    @Mock
    private EventService eventService;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private PayoutService payoutService;

    private final Organizer laura = TestData.organizer("Laura");
    private final Admin admin = TestData.admin();
    private Event event;
    private List<MoneyTransaction> transactions;

    // the example from our proposal: 120 seats at 25 euros is 3000, and 150 was refunded
    @BeforeEach
    void setUp() {
        event = TestData.event(laura, -3);
        event.complete();
        transactions = new ArrayList<>();
        transactions.add(new Payment(event, new BigDecimal("3000.00"), null));
        transactions.add(new Refund(event, new BigDecimal("150.00"), null, "Cancelled by the customer"));
    }

    @Test
    void tenPercentCommissionPays2565() {
        // arrange
        when(eventService.getEvent(1L)).thenReturn(event);
        when(transactionRepository.findByEvent(event)).thenReturn(transactions);

        // act
        Payout payout = payoutService.payOrganizer(admin, 1L, PayoutRuleType.COMMISSION, new BigDecimal("10"));

        // assert
        assertEquals(new BigDecimal("2565.00"), payout.getAmount());
        assertEquals("Commission 10%", payout.getRule());
        assertEquals("ES9121000418450200051332", payout.getIban());
        assertTrue(event.isPaidOut());
        verify(transactionRepository).save(payout);
        verify(notificationSender).send(eq("laura@example.com"), eq("Payout for Indie Night"), anyString());
    }

    @Test
    void fixedFeeIsTakenFromTheSales() {
        // arrange
        when(eventService.getEvent(1L)).thenReturn(event);
        when(transactionRepository.findByEvent(event)).thenReturn(transactions);

        // act
        Payout payout = payoutService.payOrganizer(admin, 1L, PayoutRuleType.FIXED_FEE, new BigDecimal("350.00"));

        // assert
        assertEquals(new BigDecimal("2500.00"), payout.getAmount());
    }

    @Test
    void eventThatIsNotCompletedCannotBePaid() {
        // arrange
        Event upcoming = TestData.event(laura, 10);
        when(eventService.getEvent(2L)).thenReturn(upcoming);

        // act + assert
        assertThrows(PayoutNotAllowedException.class,
                () -> payoutService.payOrganizer(admin, 2L, PayoutRuleType.COMMISSION, new BigDecimal("10")));
    }

    @Test
    void eventCannotBePaidTwice() {
        // arrange
        event.markPaidOut();
        when(eventService.getEvent(1L)).thenReturn(event);

        // act + assert
        PayoutNotAllowedException e = assertThrows(PayoutNotAllowedException.class,
                () -> payoutService.payOrganizer(admin, 1L, PayoutRuleType.COMMISSION, new BigDecimal("10")));
        assertEquals("Event EVT-0001 was already paid out", e.getMessage());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void organizerCannotPayThemselves() {
        assertThrows(UnauthorizedActionException.class,
                () -> payoutService.payOrganizer(laura, 1L, PayoutRuleType.COMMISSION, new BigDecimal("0")));
    }

    @Test
    void summaryShowsEachKindAndTheBalance() {
        // arrange
        transactions.add(new Payout(event, new BigDecimal("2565.00"), "Commission 10%", "ES9121000418450200051332"));
        event.markPaidOut();
        when(eventService.getEvent(1L)).thenReturn(event);
        when(transactionRepository.findByEvent(event)).thenReturn(transactions);

        // act
        SummaryResponse summary = payoutService.summary(admin, 1L);

        // assert
        assertEquals(new BigDecimal("3000.00"), summary.sales());
        assertEquals(new BigDecimal("150.00"), summary.refunds());
        assertEquals(new BigDecimal("2565.00"), summary.paidOut());
        // what the venue keeps is the 10% commission
        assertEquals(new BigDecimal("285.00"), summary.balance());
        assertTrue(summary.paid());
    }
}
