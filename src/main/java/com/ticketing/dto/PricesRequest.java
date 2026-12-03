package com.ticketing.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PricesRequest(@NotNull @Digits(integer = 6, fraction = 2) BigDecimal seatPrice,
                            @NotNull @Digits(integer = 6, fraction = 2) BigDecimal standingPrice) {
}
