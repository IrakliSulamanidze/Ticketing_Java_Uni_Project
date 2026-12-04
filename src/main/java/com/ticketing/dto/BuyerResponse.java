package com.ticketing.dto;

import java.math.BigDecimal;

public record BuyerResponse(String name, String email, BigDecimal spentOnEvent, BigDecimal spentOnAllEvents) {
}
