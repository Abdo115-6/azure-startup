package com.smarterp.inventory.dto;

import com.smarterp.inventory.entity.StockMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StockMovementRequest(
        @NotNull StockMovementType type,
        @NotNull @Positive Integer quantity,
        @Size(max = 160) String reference) {
}