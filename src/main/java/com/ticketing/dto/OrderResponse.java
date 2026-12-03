package com.ticketing.dto;

import com.ticketing.model.Order;
import com.ticketing.model.Ticket;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record OrderResponse(String code, String event, LocalDateTime eventStartsAt, BigDecimal total,
                            List<TicketResponse> tickets) {

    public static OrderResponse from(Order order) {
        List<TicketResponse> tickets = new ArrayList<>();
        for (Ticket ticket : order.getTickets()) {
            tickets.add(TicketResponse.from(ticket));
        }
        return new OrderResponse(order.getCode(), order.getEvent().getTitle(), order.getEvent().getStartsAt(),
                order.getTotal(), tickets);
    }
}
