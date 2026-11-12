package com.smarterp.documentai.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Smoke-test endpoint, reachable through the gateway at /api/documents/ping.
 */
@RestController
@RequestMapping("/api/documents")
public class PingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "document-ai-service", "status", "UP");
    }
}
