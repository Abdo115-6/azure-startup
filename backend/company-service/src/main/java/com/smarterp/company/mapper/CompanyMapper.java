package com.smarterp.company.mapper;

import com.smarterp.company.dto.CompanyResponse;
import com.smarterp.company.dto.CreateCompanyRequest;
import com.smarterp.company.entity.Company;

public class CompanyMapper {

    public Company toEntity(CreateCompanyRequest request, String taxIdentifier) {
        Company company = new Company();
        update(company, request, taxIdentifier);
        company.setActive(true);
        return company;
    }

    public void update(Company company, CreateCompanyRequest request, String taxIdentifier) {
        company.setName(request.name().trim());
        company.setTaxIdentifier(taxIdentifier);
        company.setIndustry(request.industry() == null ? null : request.industry().trim());
    }

    public CompanyResponse toResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getTaxIdentifier(),
                company.getIndustry(), company.isActive(), company.getCreatedAt());
    }
}