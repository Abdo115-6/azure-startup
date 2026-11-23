package com.smarterp.notification.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationHealthController {
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "notification-service", "status", "UP");
    }

    @GetMapping("/demo")
    public Map<String, Object> demo() {
        return Map.of(
                "service", "notification-service",
                "notifications", java.util.List.of(
                        Map.of("recipient", "client@example.com", "subject", "Commande confirmée", "status", "SENT"),
                        Map.of("recipient", "finance@example.com", "subject", "Facture disponible", "status", "QUEUED")
                )
        );
    }
}
