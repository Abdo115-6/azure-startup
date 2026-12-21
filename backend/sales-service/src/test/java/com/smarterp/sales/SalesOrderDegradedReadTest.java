package com.smarterp.sales;
import com.smarterp.sales.dto.SalesOrderDto;
import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.repository.SalesOrderRepository;
import com.smarterp.sales.service.SalesOrderService;
import com.smarterp.sales.lock.IdempotencyKeyLocker;
import com.smarterp.sales.model.SalesOrderLine;
import com.smarterp.sales.model.SalesOrder;

import com.smarterp.sales.feign.PartnerDto;
import com.smarterp.sales.feign.ResilientRemoteReads;
import com.smarterp.sales.notifications.SalesNotificationOutbox;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesOrderDegradedReadTest {
    @Mock SalesOrderRepository repository;
    @Mock ResilientRemoteReads remoteReads;
    @Mock IdempotencyKeyLocker idempotencyKeyLocker;
    @Mock SalesNotificationOutbox outbox;
    @InjectMocks SalesOrderService service;

    private SalesOrder order() {
        SalesOrder order = new SalesOrder();
        order.setId(12L);
        order.setPartnerId(1L);
        order.setStatus(SalesOrder.OrderStatus.PENDING);
        order.setTotalAmount(new BigDecimal("899.00"));
        SalesOrderLine line = new SalesOrderLine();
        line.setProductId(1L);
        line.setQuantity(1);
        line.setUnitPrice(new BigDecimal("899.00"));
        line.setSubtotal(new BigDecimal("899.00"));
        order.getLines().add(line);
        return order;
    }

    @Test
    void failedEnrichmentMayStillReturnLocalOrderWithNullRemoteFields() {
        when(repository.findWithLinesById(12L)).thenReturn(Optional.of(order()));
        PartnerDto absentPartner = new PartnerDto();
        absentPartner.setId(1L);
        when(remoteReads.partnerForRead(1L)).thenReturn(absentPartner);
        ProductDto absentProduct = new ProductDto();
        absentProduct.setId(1L);
        when(remoteReads.productForRead(1L)).thenReturn(absentProduct);

        SalesOrderDto dto = service.getOrderDetail(12L);
        assertEquals(12L, dto.getId());
        assertEquals(new BigDecimal("899.00"), dto.getTotalAmount());
        assertNull(dto.getPartnerName());
        assertNull(dto.getLines().get(0).getProductName());
        assertEquals(new BigDecimal("899.00"), dto.getLines().get(0).getUnitPrice());
    }

    @Test
    void rateLimitFallbackDoesNotContactRemoteServices() {
        when(repository.findWithLinesById(12L)).thenReturn(Optional.of(order()));
        RateLimiter limiter = RateLimiter.ofDefaults("test");
        RequestNotPermitted cause = RequestNotPermitted.createRequestNotPermitted(limiter);
        SalesOrderDto dto = service.localDetailFallback(12L, cause);
        assertEquals(12L, dto.getId());
        assertNull(dto.getPartnerName());
        verifyNoInteractions(remoteReads);
    }
}
