package com.ticketing.dto;

import com.ticketing.model.Seat;
import com.ticketing.model.SeatStatus;

public record SeatResponse(Long id, String label, String row, int number, SeatStatus status) {

    public static SeatResponse from(Seat seat) {
        return new SeatResponse(seat.getId(), seat.getLabel(), seat.getRowLabel(), seat.getNumber(), seat.getStatus());
    }
}
