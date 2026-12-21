package com.smarterp.procurement.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "partner-service")
public interface PartnerClient {

    @GetMapping("/api/partners/{id}")
    PartnerDto getPartnerById(@PathVariable("id") Long id);
}