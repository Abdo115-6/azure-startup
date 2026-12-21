package com.smarterp.documentai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDocumentRequest(
        @NotBlank @Size(max = 255) String originalFileName,
        @NotBlank @Size(max = 120) String contentType,
        @NotBlank @Size(max = 1000) String storageReference) {
}