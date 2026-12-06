package com.smarterp.recruitment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApplyForJobRequest(
        @NotBlank @Size(max = 160) String candidateName,
        @NotBlank @Email @Size(max = 255) String candidateEmail,
        @Size(max = 1000) String resumeReference) {
}