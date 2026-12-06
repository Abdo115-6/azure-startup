package com.smarterp.recruitment.dto;

import com.smarterp.recruitment.entity.EmploymentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateJobOpeningRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 120) String departmentName,
        @NotBlank @Size(max = 10000) String description,
        @Size(max = 160) String location,
        @NotNull EmploymentType employmentType) {
}