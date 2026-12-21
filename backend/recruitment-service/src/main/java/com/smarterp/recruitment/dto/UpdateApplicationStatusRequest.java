package com.smarterp.recruitment.dto;

import com.smarterp.recruitment.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationStatusRequest(@NotNull ApplicationStatus status) {
}