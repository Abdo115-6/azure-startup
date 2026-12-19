package com.smarterp.analytics.client;

import com.smarterp.analytics.dto.AccountingMetrics;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "accounting-service")
public interface AccountingClient {

    @GetMapping("/api/accounting/summary")
    AccountingMetrics getSummary(@RequestParam("currency") String currency);
}