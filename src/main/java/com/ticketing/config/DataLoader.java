package com.ticketing.config;

import com.ticketing.dto.EventRequest;
import com.ticketing.model.Admin;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.Order;
import com.ticketing.model.Organizer;
import com.ticketing.model.Payment;
import com.ticketing.model.Refund;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatedTicket;
import com.ticketing.model.StandingTicket;
import com.ticketing.model.Ticket;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.OrderRepository;
import com.ticketing.repository.UserRepository;
import com.ticketing.service.EventService;
import com.ticketing.service.OrderService;
import com.ticketing.service.SeatHoldService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// the database is empty on every start, so this adds people and events we can use in the demo
@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    // every sample user logs in with this password
    public static final String PASSWORD = "pass123";

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final OrderRepository orderRepository;
    private final MoneyTransactionRepository transactionRepository;
    private final EventService eventService;
    private final SeatHoldService seatHoldService;
    private final OrderService orderService;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(UserRepository userRepository, EventRepository eventRepository, OrderRepository orderRepository,
                      MoneyTransactionRepository transactionRepository, EventService eventService,
                      SeatHoldService seatHoldService, OrderService orderService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.eventService = eventService;
        this.seatHoldService = seatHoldService;
        this.orderService = orderService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String password = passwordEncoder.encode(PASSWORD);
        Customer anna = userRepository.save(new Customer("Anna Lopez", "anna@example.com", password));
        Customer ben = userRepository.save(new Customer("Ben Carter", "ben@example.com", password));
        Organizer laura = userRepository.save(new Organizer("Laura Gomez", "laura@example.com", password, "ES9121000418450200051332"));
        Organizer diego = userRepository.save(new Organizer("Diego Ruiz", "diego@example.com", password, "ES7921000813610123456789"));
        userRepository.save(new Admin("Venue Admin", "admin@example.com", password));

        // a past event that already happened, so the admin can pay laura in the demo
        // it is made by hand because the service does not allow events in the past
        Event jazz = pastEvent(laura, anna, ben);

        Event indie = eventService.createEvent(laura, new EventRequest("Indie Night", "Teatro Lumen",
                LocalDate.now().plusDays(10).atTime(21, 0), new BigDecimal("25.00"), new BigDecimal("15.00"), 100, 6, 10));
        eventService.createEvent(diego, new EventRequest("Stand-up Comedy Evening", "Teatro Lumen",
                LocalDate.now().plusDays(21).atTime(20, 0), new BigDecimal("18.00"), new BigDecimal("10.00"), 40, 4, 8));
        // this one is in about 20 hours, so anna's ticket shows that you cannot cancel less than 48 hours before
        // and she gets the 24 hour reminder in notifications.log a minute after the start
        Event openMic = eventService.createEvent(diego, new EventRequest("Open Mic", "Sala Pequena",
                LocalDateTime.now().plusHours(20).withMinute(0).withSecond(0).withNano(0), new BigDecimal("8.00"),
                new BigDecimal("5.00"), 30, 2, 6));

        // ben already bought two seats for indie night, so the seat map is not empty
        buyWithServices(ben, indie, "B-5", "B-6");
        buyWithServices(anna, openMic, "A-3");

        log.info("Sample data loaded: {} users, {} events, {} is ready to be paid out",
                userRepository.count(), eventRepository.count(), jazz.getCode());
    }

    private void buyWithServices(Customer customer, Event event, String... seatLabels) {
        List<Long> seatIds = new ArrayList<>();
        for (Seat seat : event.getSeats()) {
            for (String label : seatLabels) {
                if (seat.getLabel().equals(label)) {
                    seatIds.add(seat.getId());
                }
            }
        }
        seatHoldService.holdSeats(customer, event.getId(), seatIds);
        orderService.checkout(customer, event.getId(), 0);
    }

    private Event pastEvent(Organizer laura, Customer anna, Customer ben) {
        Event jazz = new Event("EVT-0001", "Jazz Trio Live", "Teatro Lumen", laura,
                LocalDate.now().minusDays(3).atTime(LocalTime.of(20, 30)), new BigDecimal("25.00"), new BigDecimal("15.00"), 50);
        for (int r = 0; r < 4; r++) {
            String row = String.valueOf((char) ('A' + r));
            for (int n = 1; n <= 8; n++) {
                jazz.addSeat(new Seat(jazz, row, n));
            }
        }
        eventRepository.save(jazz);

        // anna: A-1, A-2 and one standing ticket, 65 euros
        Order annasOrder = new Order("ORD-00001", anna, jazz);
        addSeat(annasOrder, jazz.getSeats().get(0), 1);
        addSeat(annasOrder, jazz.getSeats().get(1), 2);
        jazz.reserveStanding(1);
        Ticket standing = new StandingTicket("ORD-00001-3", annasOrder, jazz);
        standing.applyDiscount(0);
        annasOrder.addTicket(standing);
        save(annasOrder);

        // ben: B-1 to B-4, 100 euros
        Order bensOrder = new Order("ORD-00002", ben, jazz);
        for (int i = 0; i < 4; i++) {
            addSeat(bensOrder, jazz.getSeats().get(8 + i), i + 1);
        }
        save(bensOrder);

        // anna cancelled her standing ticket a week before, so the net sales are 165 - 15 = 150
        standing.refund();
        transactionRepository.save(new Refund(jazz, standing.getPrice(), standing, "Cancelled by the customer"));

        jazz.complete();
        return jazz;
    }

    private void addSeat(Order order, Seat seat, int number) {
        seat.sell();
        Ticket ticket = new SeatedTicket(order.getCode() + "-" + number, order, seat);
        ticket.applyDiscount(0);
        order.addTicket(ticket);
    }

    private void save(Order order) {
        orderRepository.save(order);
        transactionRepository.save(new Payment(order.getEvent(), order.getTotal(), order));
    }
}
