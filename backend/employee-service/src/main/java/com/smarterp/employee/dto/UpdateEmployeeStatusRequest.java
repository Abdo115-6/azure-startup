package com.smarterp.employee.dto;

import com.smarterp.employee.entity.EmploymentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateEmployeeStatusRequest(@NotNull EmploymentStatus status) {
}