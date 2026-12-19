package com.smarterp.analytics.service;

import com.smarterp.analytics.client.AccountingClient;
import com.smarterp.analytics.client.InventoryClient;
import com.smarterp.analytics.client.SalesDashboardClient;
import com.smarterp.analytics.dto.AccountingMetrics;
import com.smarterp.analytics.dto.SalesMetrics;
import com.smarterp.analytics.dto.StockItemMetric;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnalyticsDashboardServiceTest {

    @Test
    void keepsAvailableMetricsWhenInventoryServiceIsUnavailable() {
        SalesDashboardClient salesClient = mock(SalesDashboardClient.class);
        AccountingClient accountingClient = mock(AccountingClient.class);
        InventoryClient inventoryClient = mock(InventoryClient.class);
        when(salesClient.getDashboard()).thenReturn(
                new SalesMetrics(4, 1, 3, 0, new BigDecimal("125.00")));
        when(accountingClient.getSummary("USD")).thenReturn(
                new AccountingMetrics("USD", new BigDecimal("90.00"), new BigDecimal("20.00")));
        when(inventoryClient.getLowStockItems()).thenThrow(new IllegalStateException("service down"));

        var response = new AnalyticsDashboardService(salesClient, accountingClient, inventoryClient)
                .getDashboard("USD");

        assertEquals(4, response.sales().totalOrders());
        assertEquals("USD", response.accounting().currency());
        assertNull(response.inventory());
        assertEquals("AVAILABLE", response.sourceStatus().get("sales-service"));
        assertEquals("AVAILABLE", response.sourceStatus().get("accounting-service"));
        assertEquals("UNAVAILABLE", response.sourceStatus().get("inventory-service"));
    }

    @Test
    void countsLowStockItemsWhenAllSourcesAreAvailable() {
        SalesDashboardClient salesClient = mock(SalesDashboardClient.class);
        AccountingClient accountingClient = mock(AccountingClient.class);
        InventoryClient inventoryClient = mock(InventoryClient.class);
        when(salesClient.getDashboard()).thenReturn(
                new SalesMetrics(0, 0, 0, 0, BigDecimal.ZERO));
        when(accountingClient.getSummary("EUR")).thenReturn(
                new AccountingMetrics("EUR", BigDecimal.ZERO, BigDecimal.ZERO));
        when(inventoryClient.getLowStockItems()).thenReturn(List.of(
                new StockItemMetric(1L, "SKU-1", "Paper", "unit", 2, 5, true)));

        var response = new AnalyticsDashboardService(salesClient, accountingClient, inventoryClient)
                .getDashboard("EUR");

        assertEquals(1, response.inventory().lowStockItemCount());
        assertEquals("AVAILABLE", response.sourceStatus().get("inventory-service"));
    }
}