package com.smarterp.partner.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/partners/ping.
 */
@RestController
@RequestMapping("/api/partners")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "partner-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "partner-service",
                "partners", java.util.List.of(
                        Map.of("name", "Atlas SARL", "email", "contact@atlas.example", "state", 1),
                        Map.of("name", "Nova Industries", "email", "contact@nova.example", "state", 1),
                        Map.of("id", 16110, "name", "Demo Partner", "email", "demo.partner@smarterp.local", "state", 1)
                )
        );
    }
}
