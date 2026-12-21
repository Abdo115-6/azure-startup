package com.smarterp.analytics.controller;

import com.smarterp.analytics.dto.OperationsDashboardResponse;
import com.smarterp.analytics.service.AnalyticsDashboardService;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@Validated
public class AnalyticsDashboardController {

    private final AnalyticsDashboardService dashboardService;

    public AnalyticsDashboardController(AnalyticsDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public OperationsDashboardResponse getDashboard(
            @RequestParam(defaultValue = "USD") @Pattern(regexp = "[A-Z]{3}") String currency) {
        return dashboardService.getDashboard(currency);
    }
}