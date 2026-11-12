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
}
