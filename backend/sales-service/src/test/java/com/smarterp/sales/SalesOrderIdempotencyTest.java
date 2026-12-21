package com.smarterp.sales;
import com.smarterp.sales.model.Product;
import com.smarterp.sales.exception.IdempotencyConflictException;
import com.smarterp.sales.exception.ExternalServiceUnavailableException;
import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.repository.SalesOrderRepository;
import com.smarterp.sales.service.SalesOrderService;
import com.smarterp.sales.lock.IdempotencyKeyLocker;
import com.smarterp.sales.dto.CreateSalesOrderDto;
import com.smarterp.sales.model.SalesOrderLine;
import com.smarterp.sales.model.SalesOrder;

import com.smarterp.sales.feign.PartnerDto;
import com.smarterp.sales.feign.ResilientRemoteReads;
import com.smarterp.sales.notifications.SalesNotificationOutbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesOrderIdempotencyTest {
    @Mock SalesOrderRepository repository;
    @Mock ResilientRemoteReads remoteReads;
    @Mock IdempotencyKeyLocker idempotencyKeyLocker;
    @Mock SalesNotificationOutbox outbox;
    @InjectMocks SalesOrderService service;

    private CreateSalesOrderDto request(int quantity) {
        CreateSalesOrderDto request = new CreateSalesOrderDto();
        request.setPartnerId(1L);
        CreateSalesOrderDto.OrderLineDto line = new CreateSalesOrderDto.OrderLineDto();
        line.setProductId(1L);
        line.setQuantity(quantity);
        request.getLines().add(line);
        return request;
    }

    @Test
    void sameKeyAndPayloadReturnsSameOrderWithoutSecondInsert() {
        when(repository.findByIdempotencyKey("v6-idem-1"))
                .thenReturn(Optional.empty())
                .thenAnswer(invocation -> Optional.of(savedOrder[0]));

        PartnerDto partner = new PartnerDto();
        partner.setId(1L);
        partner.setState(1);
        when(remoteReads.partnerForWrite(1L)).thenReturn(partner);
        ProductDto product = new ProductDto();
        product.setId(1L);
        product.setPrice(new BigDecimal("899.00"));
        product.setStockQuantity(10);
        when(remoteReads.productForWrite(1L)).thenReturn(product);
        when(repository.save(any(SalesOrder.class))).thenAnswer(invocation -> {
            SalesOrder saved = invocation.getArgument(0);
            saved.setId(25L);
            savedOrder[0] = saved;
            return saved;
        });

        SalesOrder first = service.createOrder(request(1), "v6-idem-1");
        SalesOrder replay = service.createOrder(request(1), "v6-idem-1");

        assertSame(first, replay);
        assertEquals(25L, replay.getId());
        verify(repository, times(1)).save(any(SalesOrder.class));
        verify(remoteReads, times(1)).partnerForWrite(1L);
        verify(remoteReads, times(1)).productForWrite(1L);
        verify(idempotencyKeyLocker, times(2)).lock("v6-idem-1");
        verifyNoInteractions(outbox);
    }
    private final SalesOrder[] savedOrder = new SalesOrder[1];

    @Test
    void keyReusedWithDifferentPayloadGetsConflictAndNoWrites() {
        SalesOrder original = new SalesOrder();
        original.setPartnerId(1L);
        SalesOrderLine line = new SalesOrderLine();
        line.setProductId(1L);
        line.setQuantity(1);
        original.getLines().add(line);
        when(repository.findByIdempotencyKey("v6-idem-1"))
                .thenReturn(Optional.of(original));

        assertThrows(IdempotencyConflictException.class,
                () -> service.createOrder(request(2), "v6-idem-1"));
        verify(repository, never()).save(any());
        verifyNoInteractions(remoteReads, outbox);
    }

    @Test
    void missingPartnerPreventsCreationWithUnavailableError() {
        when(repository.findByIdempotencyKey("v6-idem-down"))
                .thenReturn(Optional.empty());
        when(remoteReads.partnerForWrite(1L)).thenThrow(new ExternalServiceUnavailableException("partner unavailable"));

        assertThrows(ExternalServiceUnavailableException.class,
                () -> service.createOrder(request(1), "v6-idem-down"));
        verify(repository, never()).save(any());
        verifyNoInteractions(outbox);
    }
}
