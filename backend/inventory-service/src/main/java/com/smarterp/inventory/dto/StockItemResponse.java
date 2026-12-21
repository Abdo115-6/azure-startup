package com.smarterp.inventory.dto;

import java.time.Instant;

public record StockItemResponse(
        Long id,
        String sku,
        String name,
        String unit,
        int quantityOnHand,
        int reorderLevel,
        boolean lowStock,
        Instant createdAt) {
}