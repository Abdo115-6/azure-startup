package com.smarterp.sales.feign;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PartnerDto {
    private Long id;
    private String name;
    private String email;
    private Integer state;
}
