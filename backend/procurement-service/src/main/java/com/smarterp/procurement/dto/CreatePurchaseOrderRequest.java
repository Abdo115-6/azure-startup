package com.smarterp.procurement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseOrderRequest(
        @NotNull @Positive Long supplierPartnerId,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @FutureOrPresent LocalDate expectedDeliveryDate,
        @NotEmpty List<@Valid PurchaseOrderLineRequest> lines) {
}