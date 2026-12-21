package com.smarterp.analytics.client;

import com.smarterp.analytics.dto.StockItemMetric;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @GetMapping("/api/inventory/items/low-stock")
    List<StockItemMetric> getLowStockItems();
}