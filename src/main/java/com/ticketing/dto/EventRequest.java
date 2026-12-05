package com.ticketing.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 100) String venue,
        @NotNull LocalDateTime startsAt,
        @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal seatPrice,
        @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal standingPrice,
        @Min(0) int standingCapacity,
        @Min(1) @Max(26) int rows,
        @Min(1) @Max(30) int seatsPerRow) {
}
