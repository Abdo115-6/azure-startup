package com.smarterp.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SaveEmployeeRequest(
        @NotBlank @Size(max = 40) String employeeNumber,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 40) String phone,
        @NotBlank @Size(max = 120) String jobTitle,
        @NotBlank @Size(max = 120) String departmentName,
        @NotNull @PastOrPresent LocalDate hireDate) {
}