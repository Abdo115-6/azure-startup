package com.smarterp.employee.service;

import com.smarterp.employee.dto.EmployeeResponse;
import com.smarterp.employee.dto.SaveEmployeeRequest;
import com.smarterp.employee.dto.UpdateEmployeeStatusRequest;
import com.smarterp.employee.entity.Employee;
import com.smarterp.employee.entity.EmploymentStatus;
import com.smarterp.employee.mapper.EmployeeMapper;
import com.smarterp.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository repository;
    private final EmployeeMapper mapper;

    public EmployeeResponse create(SaveEmployeeRequest request) {
        ensureUnique(request, null);
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> list(String department, EmploymentStatus status) {
        String departmentFilter = department == null || department.isBlank() ? null : department.trim();
        return repository.search(departmentFilter, status).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public EmployeeResponse update(Long id, SaveEmployeeRequest request) {
        Employee employee = find(id);
        ensureUnique(request, id);
        mapper.update(employee, request);
        return mapper.toResponse(repository.save(employee));
    }

    public EmployeeResponse updateStatus(Long id, UpdateEmployeeStatusRequest request) {
        Employee employee = find(id);
        if (!isAllowedTransition(employee.getStatus(), request.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot move an employee from " + employee.getStatus() + " to " + request.status());
        }
        employee.setStatus(request.status());
        return mapper.toResponse(repository.save(employee));
    }

    private boolean isAllowedTransition(EmploymentStatus current, EmploymentStatus next) {
        if (current == next) {
            return true;
        }
        return switch (current) {
            case ACTIVE -> next == EmploymentStatus.ON_LEAVE || next == EmploymentStatus.TERMINATED;
            case ON_LEAVE -> next == EmploymentStatus.ACTIVE || next == EmploymentStatus.TERMINATED;
            case TERMINATED -> false;
        };
    }

    private Employee find(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee " + id + " was not found"));
    }

    private void ensureUnique(SaveEmployeeRequest request, Long currentId) {
        String employeeNumber = request.employeeNumber().trim().toUpperCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        boolean numberExists = currentId == null
                ? repository.existsByEmployeeNumberIgnoreCase(employeeNumber)
                : repository.existsByEmployeeNumberIgnoreCaseAndIdNot(employeeNumber, currentId);
        boolean emailExists = currentId == null
                ? repository.existsByEmailIgnoreCase(email)
                : repository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (numberExists || emailExists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee number or email is already in use");
        }
    }
}