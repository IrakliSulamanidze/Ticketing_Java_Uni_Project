package com.ticketing.model;

import com.ticketing.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TicketTest {

    private final Customer anna = TestData.customer("Anna");
    private final Event event = TestData.event(TestData.organizer("Laura"), 10);
    private final Order order = new Order("ORD-00001", anna, event);

    @Test
    void eachTicketTypeTakesItsOwnPrice() {
        Ticket seated = new SeatedTicket("ORD-00001-1", order, event.getSeats().get(0));
        Ticket standing = new StandingTicket("ORD-00001-2", order, event);

        seated.applyDiscount(0);
        standing.applyDiscount(10);

        assertEquals(new BigDecimal("25.00"), seated.getPrice());
        assertEquals(new BigDecimal("13.50"), standing.getPrice());
    }

    @Test
    void seatedTicketPrintsItsSeat() {
        Ticket ticket = new SeatedTicket("ORD-00001-1", order, event.getSeats().get(0));
        ticket.applyDiscount(0);

        assertEquals("Ticket ORD-00001-1, 25.00 EUR, VALID, seat A-1", ticket.toString());
    }
}
