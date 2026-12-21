package com.smarterp.analytics.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record OperationsDashboardResponse(
        Instant generatedAt,
        String currency,
        SalesMetrics sales,
        AccountingMetrics accounting,
        InventoryMetrics inventory,
        Map<String, String> sourceStatus) {

    public record InventoryMetrics(long lowStockItemCount, List<StockItemMetric> lowStockItems) {
    }
}