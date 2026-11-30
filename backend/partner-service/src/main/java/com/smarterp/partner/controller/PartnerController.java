package com.smarterp.partner.controller;

import com.smarterp.common.exception.ResourceNotFoundException;
import com.smarterp.partner.model.Partner;
import com.smarterp.partner.dto.PartnerDto;
import com.smarterp.partner.repository.PartnerRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/partners")
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerRepository partnerRepository;

    @GetMapping
    public List<PartnerDto> listPartners() {
        return partnerRepository.findAll().stream().map(this::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerDto createPartner(@Valid @RequestBody PartnerDto request) {
        if (partnerRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new com.smarterp.common.exception.BusinessException("Partner email already exists");
        }
        Partner partner = new Partner();
        partner.setName(request.getName().trim());
        partner.setEmail(request.getEmail().trim());
        partner.setState(request.getState());
        return toDto(partnerRepository.save(partner));
    }

    @GetMapping("/{id}")
    public PartnerDto getPartner(@PathVariable Long id) {
        Partner partner = partnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Partner", id));

        return toDto(partner);
    }

    @PutMapping("/{id}")
    public PartnerDto updatePartner(@PathVariable Long id, @Valid @RequestBody PartnerDto request) {
        Partner partner = partnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Partner", id));
        if (partnerRepository.existsByEmailIgnoreCaseAndIdNot(request.getEmail(), id)) {
            throw new com.smarterp.common.exception.BusinessException("Partner email already exists");
        }
        partner.setName(request.getName().trim());
        partner.setEmail(request.getEmail().trim());
        partner.setState(request.getState());
        return toDto(partnerRepository.save(partner));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePartner(@PathVariable Long id) {
        if (!partnerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Partner", id);
        }
        partnerRepository.deleteById(id);
    }

    private PartnerDto toDto(Partner partner) {
        PartnerDto dto = new PartnerDto();
        dto.setId(partner.getId());
        dto.setName(partner.getName());
        dto.setEmail(partner.getEmail());
        dto.setState(partner.getState());
        return dto;
    }
}
