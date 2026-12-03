package com.ticketing.dto;

import com.ticketing.rule.PayoutRuleType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

// value is the percent for a commission, or the amount in euros for a fixed fee
public record PayoutRequest(@NotNull Long eventId, @NotNull PayoutRuleType type,
                            @NotNull @Digits(integer = 6, fraction = 2) BigDecimal value) {
}
