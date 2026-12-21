package com.smarterp.partner.mapper;

import com.smarterp.partner.dto.PartnerDto;
import com.smarterp.partner.model.Partner;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class PartnerMapper {

    public Partner toEntity(PartnerDto dto) {
        Partner partner = new Partner();
        update(partner, dto);
        return partner;
    }

    public void update(Partner partner, PartnerDto dto) {
        partner.setName(dto.getName().trim());
        partner.setEmail(dto.getEmail().trim().toLowerCase(Locale.ROOT));
        partner.setState(dto.getState());
    }

    public PartnerDto toDto(Partner partner) {
        PartnerDto dto = new PartnerDto();
        dto.setId(partner.getId());
        dto.setName(partner.getName());
        dto.setEmail(partner.getEmail());
        dto.setState(partner.getState());
        return dto;
    }
}