package com.smarterp.procurement.dto;

import java.math.BigDecimal;

public record PurchaseOrderLineResponse(
        Long id,
        String productSku,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {
}