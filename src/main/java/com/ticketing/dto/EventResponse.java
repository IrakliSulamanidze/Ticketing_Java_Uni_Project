package com.ticketing.dto;

import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(Long id, String code, String title, String venue, String organizer, Long organizerId,
                            LocalDateTime startsAt, EventStatus status, BigDecimal seatPrice, BigDecimal standingPrice,
                            int seatsLeft, int standingLeft, int ticketsSold) {

    public static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getCode(), event.getTitle(), event.getVenue(),
                event.getOrganizer().getName(), event.getOrganizer().getId(), event.getStartsAt(), event.getStatus(),
                event.getSeatPrice(), event.getStandingPrice(), event.getSeatsLeft(), event.getStandingLeft(),
                event.getTicketsSold());
    }
}
