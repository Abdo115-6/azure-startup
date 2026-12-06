package com.smarterp.inventory.dto;

import com.smarterp.inventory.entity.StockMovementType;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        String sku,
        StockMovementType type,
        int quantityChange,
        String reference,
        Instant createdAt) {
}