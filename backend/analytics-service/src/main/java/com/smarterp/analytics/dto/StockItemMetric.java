package com.smarterp.analytics.dto;

public record StockItemMetric(
        Long id,
        String sku,
        String name,
        String unit,
        int quantityOnHand,
        int reorderLevel,
        boolean lowStock) {
}