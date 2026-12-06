package com.smarterp.accounting.dto;

import com.smarterp.accounting.entity.AccountingEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AccountingEntryResponse(
        Long id,
        AccountingEntryType type,
        String description,
        BigDecimal amount,
        String currency,
        Long partnerId,
        LocalDate entryDate,
        Instant createdAt) {
}