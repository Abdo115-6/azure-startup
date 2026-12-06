package com.smarterp.procurement.dto;

public record PurchaseOrderDetailsResponse(
        PurchaseOrderResponse purchaseOrder,
        SupplierSummaryResponse supplier) {
}