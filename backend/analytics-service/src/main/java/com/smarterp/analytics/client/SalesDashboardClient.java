package com.smarterp.analytics.client;

import com.smarterp.analytics.dto.SalesMetrics;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "sales-service")
public interface SalesDashboardClient {

    @GetMapping("/api/orders/dashboard")
    SalesMetrics getDashboard();
}