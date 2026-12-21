package com.smarterp.company.dto;

import java.time.Instant;

public record CompanyResponse(Long id, String name, String taxIdentifier, String industry, boolean active, Instant createdAt) {
}