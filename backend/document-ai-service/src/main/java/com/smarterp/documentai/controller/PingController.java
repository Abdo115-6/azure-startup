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

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "document-ai-service",
                "documents", java.util.List.of(
                        Map.of("name", "invoice-001.pdf", "type", "INVOICE", "status", "READY"),
                        Map.of("name", "purchase-order-001.pdf", "type", "PURCHASE_ORDER", "status", "READY")
                )
        );
    }
}
