package com.ticketing;

import com.ticketing.dto.BuyerResponse;
import com.ticketing.model.Event;
import com.ticketing.model.User;
import com.ticketing.service.EventService;
import com.ticketing.service.NotificationSender;
import com.ticketing.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TicketingApplicationTests {

    // the sample data sends messages, and the tests should not write them into the real notifications.log
    @MockBean
    private NotificationSender notificationSender;

    @Autowired
    private EventService eventService;

    @Autowired
    private UserService userService;

    // checks that the whole app starts and the sample data loads
    @Test
    void contextLoads() {
    }

    // the real query on the sample data, anna's open mic ticket is diego's event so it is not in her total
    @Test
    void lauraSeesTheBuyersOfJazzTrioLive() {
        // arrange
        User laura = userService.getByEmail("laura@example.com");
        Long jazzId = null;
        for (Event event : eventService.listEvents()) {
            if (event.getTitle().equals("Jazz Trio Live")) {
                jazzId = event.getId();
            }
        }

        // act
        List<BuyerResponse> buyers = eventService.buyers(laura, jazzId);

        // assert: anna paid 65.00 and got 15.00 back
        assertEquals(2, buyers.size());
        assertEquals("ben@example.com", buyers.get(0).email());
        assertEquals(new BigDecimal("100.00"), buyers.get(0).spentOnEvent());
        assertEquals(new BigDecimal("150.00"), buyers.get(0).spentOnAllEvents());
        assertEquals("anna@example.com", buyers.get(1).email());
        assertEquals(new BigDecimal("50.00"), buyers.get(1).spentOnEvent());
        assertEquals(new BigDecimal("50.00"), buyers.get(1).spentOnAllEvents());
    }
}
