package com.smarterp.documentai.dto;

import com.smarterp.documentai.entity.DocumentStatus;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        String originalFileName,
        String contentType,
        String storageReference,
        DocumentStatus status,
        String extractedText,
        Instant createdAt) {
}