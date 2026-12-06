package com.smarterp.company.entity;

import com.smarterp.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "companies")
public class Company extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "tax_identifier", nullable = false, unique = true, length = 80)
    private String taxIdentifier;

    @Column(length = 120)
    private String industry;

    @Column(nullable = false)
    private boolean active;
}