package com.ticketing.dto;

import com.ticketing.model.SeatHold;

import java.time.LocalDateTime;

public record HoldResponse(Long id, Long eventId, Long seatId, String seat, LocalDateTime expiresAt) {

    public static HoldResponse from(SeatHold hold) {
        return new HoldResponse(hold.getId(), hold.getSeat().getEvent().getId(), hold.getSeat().getId(),
                hold.getSeat().getLabel(), hold.getExpiresAt());
    }
}
