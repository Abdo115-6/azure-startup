package com.smarterp.accounting.dto;

import java.math.BigDecimal;

public record AccountingSummaryResponse(String currency, BigDecimal payments, BigDecimal expenses) {
}