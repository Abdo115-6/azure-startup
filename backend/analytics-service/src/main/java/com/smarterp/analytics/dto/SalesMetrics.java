package com.smarterp.analytics.dto;

import java.math.BigDecimal;

public record SalesMetrics(
        long totalOrders,
        long pendingOrders,
        long confirmedOrders,
        long cancelledOrders,
        BigDecimal totalAmount) {
}