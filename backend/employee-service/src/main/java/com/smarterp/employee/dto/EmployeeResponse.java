package com.smarterp.employee.dto;

import com.smarterp.employee.entity.EmploymentStatus;

import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String employeeNumber,
        String firstName,
        String lastName,
        String email,
        String phone,
        String jobTitle,
        String departmentName,
        LocalDate hireDate,
        EmploymentStatus status,
        Instant createdAt) {
}