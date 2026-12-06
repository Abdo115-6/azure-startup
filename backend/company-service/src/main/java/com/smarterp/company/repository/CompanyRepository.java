package com.smarterp.company.repository;

import com.smarterp.company.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    boolean existsByTaxIdentifierIgnoreCase(String taxIdentifier);
    boolean existsByTaxIdentifierIgnoreCaseAndIdNot(String taxIdentifier, Long id);
}