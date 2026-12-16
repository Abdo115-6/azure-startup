package com.smarterp.sales.dto;

import java.math.BigDecimal;

public record SalesDashboardResponse(
        long totalOrders,
        long pendingOrders,
        long confirmedOrders,
        long cancelledOrders,
        BigDecimal totalAmount) {
}
