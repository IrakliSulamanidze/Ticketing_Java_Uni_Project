package com.ticketing.dto;

import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;

import java.math.BigDecimal;

public record TicketResponse(Long id, String code, String place, BigDecimal price, TicketStatus status) {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(ticket.getId(), ticket.getCode(), ticket.getPlace(), ticket.getPrice(), ticket.getStatus());
    }
}
