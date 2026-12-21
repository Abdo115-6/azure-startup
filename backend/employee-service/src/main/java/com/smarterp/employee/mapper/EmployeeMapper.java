package com.smarterp.employee.mapper;

import com.smarterp.employee.dto.EmployeeResponse;
import com.smarterp.employee.dto.SaveEmployeeRequest;
import com.smarterp.employee.entity.Employee;
import com.smarterp.employee.entity.EmploymentStatus;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class EmployeeMapper {

    public Employee toEntity(SaveEmployeeRequest request) {
        Employee employee = new Employee();
        update(employee, request);
        employee.setStatus(EmploymentStatus.ACTIVE);
        return employee;
    }

    public void update(Employee employee, SaveEmployeeRequest request) {
        employee.setEmployeeNumber(request.employeeNumber().trim().toUpperCase(Locale.ROOT));
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        employee.setPhone(request.phone() == null ? null : request.phone().trim());
        employee.setJobTitle(request.jobTitle().trim());
        employee.setDepartmentName(request.departmentName().trim());
        employee.setHireDate(request.hireDate());
    }

    public EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getEmployeeNumber(), employee.getFirstName(),
                employee.getLastName(), employee.getEmail(), employee.getPhone(), employee.getJobTitle(),
                employee.getDepartmentName(), employee.getHireDate(), employee.getStatus(), employee.getCreatedAt());
    }
}