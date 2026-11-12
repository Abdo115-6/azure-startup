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
}
