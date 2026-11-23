package com.smarterp.accounting.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/accounting/ping.
 */
@RestController
@RequestMapping("/api/accounting")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "accounting-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "accounting-service",
                "entries", java.util.List.of(
                        Map.of("reference", "INV-2026-001", "amount", 899.00, "type", "SALE"),
                        Map.of("reference", "INV-2026-002", "amount", 179.50, "type", "SALE")
                )
        );
    }
}
