package com.smarterp.notification;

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
}
