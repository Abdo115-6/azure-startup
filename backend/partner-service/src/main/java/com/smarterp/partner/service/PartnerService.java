package com.smarterp.partner.service;

import com.smarterp.common.exception.BusinessException;
import com.smarterp.common.exception.ResourceNotFoundException;
import com.smarterp.partner.dto.PartnerDto;
import com.smarterp.partner.mapper.PartnerMapper;
import com.smarterp.partner.model.Partner;
import com.smarterp.partner.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PartnerService {

    private final PartnerRepository repository;
    private final PartnerMapper mapper;

    @Transactional(readOnly = true)
    public List<PartnerDto> listPartners() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public PartnerDto createPartner(PartnerDto request) {
        ensureEmailAvailable(request.getEmail(), null);
        return mapper.toDto(repository.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public PartnerDto getPartner(Long id) {
        return mapper.toDto(find(id));
    }

    public PartnerDto updatePartner(Long id, PartnerDto request) {
        Partner partner = find(id);
        ensureEmailAvailable(request.getEmail(), id);
        mapper.update(partner, request);
        return mapper.toDto(repository.save(partner));
    }

    public void deletePartner(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Partner", id);
        }
        repository.deleteById(id);
    }

    private Partner find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Partner", id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        boolean exists = currentId == null
                ? repository.existsByEmailIgnoreCase(email)
                : repository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (exists) {
            throw new BusinessException("Partner email already exists");
        }
    }
}