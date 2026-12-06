package com.smarterp.accounting.dto;

import com.smarterp.accounting.entity.AccountingEntryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateAccountingEntryRequest(
        @NotNull AccountingEntryType type,
        @NotBlank @Size(max = 240) String description,
        @NotNull @Positive BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        Long partnerId,
        @NotNull LocalDate entryDate) {
}