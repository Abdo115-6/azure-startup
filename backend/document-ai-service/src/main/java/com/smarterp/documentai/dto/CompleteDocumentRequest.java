package com.smarterp.documentai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompleteDocumentRequest(@NotBlank @Size(max = 1000000) String extractedText) {
}