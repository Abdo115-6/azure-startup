package com.smarterp.analytics.service;

import com.smarterp.analytics.client.AccountingClient;
import com.smarterp.analytics.client.InventoryClient;
import com.smarterp.analytics.client.SalesDashboardClient;
import com.smarterp.analytics.dto.AccountingMetrics;
import com.smarterp.analytics.dto.OperationsDashboardResponse;
import com.smarterp.analytics.dto.SalesMetrics;
import com.smarterp.analytics.dto.StockItemMetric;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class AnalyticsDashboardService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AnalyticsDashboardService.class);

    private final SalesDashboardClient salesClient;
    private final AccountingClient accountingClient;
    private final InventoryClient inventoryClient;

    public AnalyticsDashboardService(
            SalesDashboardClient salesClient,
            AccountingClient accountingClient,
            InventoryClient inventoryClient) {
        this.salesClient = salesClient;
        this.accountingClient = accountingClient;
        this.inventoryClient = inventoryClient;
    }

    public OperationsDashboardResponse getDashboard(String currency) {
        Map<String, String> sourceStatus = new LinkedHashMap<>();
        SalesMetrics sales = fetch("sales-service", salesClient::getDashboard, sourceStatus);
        AccountingMetrics accounting = fetch(
                "accounting-service", () -> accountingClient.getSummary(currency), sourceStatus);
        List<StockItemMetric> lowStockItems = fetch(
                "inventory-service", inventoryClient::getLowStockItems, sourceStatus);

        OperationsDashboardResponse.InventoryMetrics inventory = lowStockItems == null
                ? null
                : new OperationsDashboardResponse.InventoryMetrics(lowStockItems.size(), lowStockItems);

        return new OperationsDashboardResponse(
                Instant.now(), currency, sales, accounting, inventory, Map.copyOf(sourceStatus));
    }

    private <T> T fetch(String source, Supplier<T> request, Map<String, String> sourceStatus) {
        try {
            T response = request.get();
            sourceStatus.put(source, "AVAILABLE");
            return response;
        } catch (RuntimeException exception) {
            sourceStatus.put(source, "UNAVAILABLE");
            LOGGER.warn("Dashboard source {} is unavailable", source, exception);
            return null;
        }
    }
}