package com.ticketing.dto;

import com.ticketing.model.EventStatus;

import java.math.BigDecimal;

public record SummaryResponse(String code, String title, EventStatus status, BigDecimal sales, BigDecimal refunds,
                              BigDecimal paidOut, BigDecimal balance, boolean paid) {
}
