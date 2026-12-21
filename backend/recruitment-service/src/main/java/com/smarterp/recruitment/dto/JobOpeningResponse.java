package com.smarterp.recruitment.dto;

import com.smarterp.recruitment.entity.EmploymentType;
import com.smarterp.recruitment.entity.JobStatus;

import java.time.Instant;

public record JobOpeningResponse(
        Long id,
        String title,
        String departmentName,
        String description,
        String location,
        EmploymentType employmentType,
        JobStatus status,
        Instant createdAt) {
}