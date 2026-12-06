package com.smarterp.recruitment.dto;

import com.smarterp.recruitment.entity.JobStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateJobStatusRequest(@NotNull JobStatus status) {
}