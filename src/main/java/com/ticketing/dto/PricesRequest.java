package com.ticketing.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PricesRequest(@NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal seatPrice,
                            @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal standingPrice) {
}
