package com.smarterp.procurement.dto;

import com.smarterp.procurement.entity.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderResponse(
        Long id,
        Long supplierPartnerId,
        String currency,
        LocalDate expectedDeliveryDate,
        BigDecimal totalAmount,
        PurchaseOrderStatus status,
        List<PurchaseOrderLineResponse> lines,
        Instant createdAt) {
}