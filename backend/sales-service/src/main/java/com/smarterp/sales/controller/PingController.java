package com.smarterp.sales.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/sales/ping.
 */
@RestController
@RequestMapping("/api/sales")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "sales-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "sales-service",
                "products", java.util.List.of(
                        Map.of("sku", "PC-001", "name", "Ordinateur portable", "stock", 12),
                        Map.of("sku", "MON-24", "name", "Ecran 24 pouces", "stock", 25)
                )
        );
    }
}
