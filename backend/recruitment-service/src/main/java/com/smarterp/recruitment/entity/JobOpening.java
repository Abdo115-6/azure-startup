package com.smarterp.recruitment.entity;

import com.smarterp.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "job_openings")
public class JobOpening extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "department_name", nullable = false, length = 120)
    private String departmentName;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(length = 160)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status;
}