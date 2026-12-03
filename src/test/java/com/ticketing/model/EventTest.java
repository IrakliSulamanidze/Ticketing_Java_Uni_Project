package com.ticketing.model;

import com.ticketing.TestData;
import com.ticketing.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventTest {

    @Test
    void negativePriceIsRejected() {
        Event event = TestData.event(TestData.organizer("Laura"), 10);

        assertThrows(InvalidInputException.class,
                () -> event.changePrices(new BigDecimal("-5.00"), new BigDecimal("15.00")));
        assertEquals(new BigDecimal("25.00"), event.getSeatPrice());
    }

    @Test
    void newEventHasAllPlacesFree() {
        Event event = TestData.event(TestData.organizer("Laura"), 10);

        assertEquals(10, event.getSeatsLeft());
        assertEquals(10, event.getStandingLeft());
        assertEquals(0, event.getTicketsSold());
    }
}
