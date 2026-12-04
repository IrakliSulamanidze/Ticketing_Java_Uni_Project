package com.ticketing.service;

import com.ticketing.exception.HoldExpiredException;
import com.ticketing.exception.InvalidInputException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Customer;
import com.ticketing.model.Event;
import com.ticketing.model.Order;
import com.ticketing.model.Payment;
import com.ticketing.model.SeatHold;
import com.ticketing.model.SeatedTicket;
import com.ticketing.model.StandingTicket;
import com.ticketing.model.Ticket;
import com.ticketing.model.User;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.repository.OrderRepository;
import com.ticketing.repository.SeatHoldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class OrderService {

    // 5 or more tickets in one order get 10% off every ticket
    public static final int GROUP_SIZE = 5;
    public static final int GROUP_DISCOUNT = 10;

    private final OrderRepository orderRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final MoneyTransactionRepository transactionRepository;
    private final EventService eventService;
    private final AuditService auditService;
    private final NotificationSender notificationSender;

    public OrderService(OrderRepository orderRepository, SeatHoldRepository seatHoldRepository,
                        MoneyTransactionRepository transactionRepository, EventService eventService,
                        AuditService auditService, NotificationSender notificationSender) {
        this.orderRepository = orderRepository;
        this.seatHoldRepository = seatHoldRepository;
        this.transactionRepository = transactionRepository;
        this.eventService = eventService;
        this.auditService = auditService;
        this.notificationSender = notificationSender;
    }

    // buys the seats the customer is holding for this event, plus some standing places
    public Order checkout(User user, Long eventId, int standingCount) {
        Customer customer = asCustomer(user);
        Event event = eventService.getEvent(eventId);
        event.checkOnSale();

        List<SeatHold> holds = new ArrayList<>();
        for (SeatHold hold : seatHoldRepository.findByCustomerAndActiveTrue(customer)) {
            if (hold.getSeat().getEvent().equals(event)) {
                holds.add(hold);
            }
        }
        int ticketCount = holds.size() + standingCount;
        if (ticketCount == 0) {
            throw new InvalidInputException("Your order is empty, hold a seat or add standing tickets first");
        }
        for (SeatHold hold : holds) {
            if (hold.isExpired()) {
                throw new HoldExpiredException("Your hold on seat " + hold.getSeat().getLabel() + " has expired");
            }
        }
        if (standingCount > 0) {
            event.reserveStanding(standingCount);
        }

        int discount = 0;
        if (ticketCount >= GROUP_SIZE) {
            discount = GROUP_DISCOUNT;
        }
        String code = String.format("ORD-%05d", orderRepository.count() + 1);
        Order order = new Order(code, customer, event);
        int n = 1;
        for (SeatHold hold : holds) {
            hold.getSeat().sell();
            hold.release();
            Ticket ticket = new SeatedTicket(code + "-" + n, order, hold.getSeat());
            ticket.applyDiscount(discount);
            order.addTicket(ticket);
            n++;
        }
        for (int i = 0; i < standingCount; i++) {
            Ticket ticket = new StandingTicket(code + "-" + n, order, event);
            ticket.applyDiscount(discount);
            order.addTicket(ticket);
            n++;
        }
        orderRepository.save(order);
        transactionRepository.save(new Payment(event, order.getTotal(), order));
        auditService.record(customer.getEmail(), "CHECKOUT",
                code + ", " + ticketCount + " tickets for " + event.getCode() + ", total " + order.getTotal());
        notificationSender.send(customer.getEmail(), "Your tickets for " + event.getTitle(),
                "Order " + code + ", " + ticketCount + " tickets, total " + order.getTotal() + " EUR");
        return order;
    }

    @Transactional(readOnly = true)
    public List<Order> myOrders(User user) {
        return orderRepository.findByCustomerOrderByIdDesc(asCustomer(user));
    }

    private Customer asCustomer(User user) {
        if (!(user instanceof Customer)) {
            throw new UnauthorizedActionException("Only customers can buy tickets");
        }
        return (Customer) user;
    }
}
