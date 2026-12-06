package com.smarterp.recruitment.dto;

import com.smarterp.recruitment.entity.ApplicationStatus;

import java.time.Instant;

public record JobApplicationResponse(
        Long id,
        Long jobOpeningId,
        String candidateName,
        String candidateEmail,
        String resumeReference,
        ApplicationStatus status,
        Instant createdAt) {
}