package com.smarterp.procurement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PurchaseOrderLineRequest(
        @NotBlank @Size(max = 100) String productSku,
        @NotBlank @Size(max = 200) String description,
        @Positive int quantity,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal unitPrice) {
}