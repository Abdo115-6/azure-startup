package com.smarterp.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCompanyRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 80) String taxIdentifier,
        @Size(max = 120) String industry) {
}