package com.ticketing;

import com.ticketing.service.NotificationSender;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class TicketingApplicationTests {

    // the sample data sends messages, and the tests should not write them into the real notifications.log
    @MockBean
    private NotificationSender notificationSender;

    // checks that the whole app starts and the sample data loads
    @Test
    void contextLoads() {
    }
}
