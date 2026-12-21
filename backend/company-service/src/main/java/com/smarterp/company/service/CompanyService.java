package com.smarterp.company.service;

import com.smarterp.company.config.CompanyPolicy;
import com.smarterp.company.dto.CompanyResponse;
import com.smarterp.company.dto.CreateCompanyRequest;
import com.smarterp.company.entity.Company;
import com.smarterp.company.event.CompanyCreatedEvent;
import com.smarterp.company.mapper.CompanyMapper;
import com.smarterp.company.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private final CompanyRepository repository;
    private final CompanyPolicy policy;
    private final CompanyMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public CompanyResponse create(CreateCompanyRequest request) {
        String taxIdentifier = policy.normalizeTaxIdentifier(request.taxIdentifier());
        if (repository.existsByTaxIdentifierIgnoreCase(taxIdentifier)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Company tax identifier already exists");
        }
        Company company = repository.save(mapper.toEntity(request, taxIdentifier));
        eventPublisher.publishEvent(new CompanyCreatedEvent(company.getId(), company.getName(), company.getTaxIdentifier()));
        return mapper.toResponse(company);
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> list() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public CompanyResponse update(Long id, CreateCompanyRequest request) {
        Company company = find(id);
        String taxIdentifier = policy.normalizeTaxIdentifier(request.taxIdentifier());
        if (repository.existsByTaxIdentifierIgnoreCaseAndIdNot(taxIdentifier, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Company tax identifier already exists");
        }
        mapper.update(company, request, taxIdentifier);
        return mapper.toResponse(repository.save(company));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Company " + id + " was not found");
        }
        repository.deleteById(id);
    }

    private Company find(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Company " + id + " was not found"));
    }
}