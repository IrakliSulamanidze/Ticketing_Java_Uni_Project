package com.ticketing;

import com.ticketing.model.Admin;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.Organizer;
import com.ticketing.model.Seat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// the same people and event for every test, so the tests stay short
public class TestData {

    public static Customer customer(String name) {
        return new Customer(name, name.toLowerCase() + "@example.com", "encoded");
    }

    public static Organizer organizer(String name) {
        return new Organizer(name, name.toLowerCase() + "@example.com", "encoded", "ES9121000418450200051332");
    }

    public static Admin admin() {
        return new Admin("Admin", "admin@example.com", "encoded");
    }

    // rows A and B with 5 seats each, seats cost 25 and standing 15, 10 standing places
    public static Event event(Organizer organizer, int daysFromNow) {
        Event event = new Event("EVT-0001", "Indie Night", "Teatro Lumen", organizer,
                LocalDateTime.now().plusDays(daysFromNow), new BigDecimal("25.00"), new BigDecimal("15.00"), 10);
        for (int n = 1; n <= 5; n++) {
            event.addSeat(new Seat(event, "A", n));
        }
        for (int n = 1; n <= 5; n++) {
            event.addSeat(new Seat(event, "B", n));
        }
        return event;
    }
}
