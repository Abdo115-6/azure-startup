package com.smarterp.analytics.dto;

import java.math.BigDecimal;

public record AccountingMetrics(String currency, BigDecimal payments, BigDecimal expenses) {
}