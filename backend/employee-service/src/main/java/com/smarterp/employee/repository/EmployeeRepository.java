package com.smarterp.employee.repository;

import com.smarterp.employee.entity.Employee;
import com.smarterp.employee.entity.EmploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);
    boolean existsByEmployeeNumberIgnoreCaseAndIdNot(String employeeNumber, Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
        @Query("select employee from Employee employee "
            + "where (:departmentName is null or lower(employee.departmentName) = lower(:departmentName)) "
            + "and (:status is null or employee.status = :status) "
            + "order by employee.lastName asc, employee.firstName asc")
        List<Employee> search(
            @Param("departmentName") String departmentName,
            @Param("status") EmploymentStatus status);
}