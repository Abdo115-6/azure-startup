package com.smarterp.partner.controller;

import com.smarterp.partner.dto.PartnerDto;
import com.smarterp.partner.service.PartnerService;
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

    private final PartnerService partnerService;

    @GetMapping
    public List<PartnerDto> listPartners() {
        return partnerService.listPartners();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerDto createPartner(@Valid @RequestBody PartnerDto request) {
        return partnerService.createPartner(request);
    }

    @GetMapping("/{id}")
    public PartnerDto getPartner(@PathVariable Long id) {
        return partnerService.getPartner(id);
    }

    @PutMapping("/{id}")
    public PartnerDto updatePartner(@PathVariable Long id, @Valid @RequestBody PartnerDto request) {
        return partnerService.updatePartner(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePartner(@PathVariable Long id) {
        partnerService.deletePartner(id);
    }
}
