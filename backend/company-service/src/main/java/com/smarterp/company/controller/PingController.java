package com.smarterp.company.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/company/ping.
 */
@RestController
@RequestMapping("/api/company")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "company-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "company-service",
                "companies", java.util.List.of(
                        Map.of("name", "Atlas SARL", "taxId", "MA-0001", "active", true),
                        Map.of("name", "Nova Industries", "taxId", "MA-0002", "active", true)
                )
        );
    }
}
