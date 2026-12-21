package com.smarterp.auth.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/auth/ping.
 */
@RestController
@RequestMapping("/api/auth")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "auth-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "auth-service",
                "users", java.util.List.of(
                        Map.of("email", "admin@smarterp.local", "role", "ADMIN", "active", true),
                        Map.of("email", "buyer@smarterp.local", "role", "USER", "active", true)
                )
        );
    }
}
