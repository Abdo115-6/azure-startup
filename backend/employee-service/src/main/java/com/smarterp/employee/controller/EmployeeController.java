package com.smarterp.employee.controller;

import com.smarterp.employee.dto.EmployeeResponse;
import com.smarterp.employee.dto.SaveEmployeeRequest;
import com.smarterp.employee.dto.UpdateEmployeeStatusRequest;
import com.smarterp.employee.entity.EmploymentStatus;
import com.smarterp.employee.service.EmployeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService service;

    @GetMapping
    public List<EmployeeResponse> list(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) EmploymentStatus status) {
        return service.list(department, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody SaveEmployeeRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable @Positive Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable @Positive Long id, @Valid @RequestBody SaveEmployeeRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public EmployeeResponse updateStatus(
            @PathVariable @Positive Long id,
            @Valid @RequestBody UpdateEmployeeStatusRequest request) {
        return service.updateStatus(id, request);
    }
}