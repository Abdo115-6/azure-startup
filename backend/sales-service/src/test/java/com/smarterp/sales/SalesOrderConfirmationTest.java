package com.smarterp.sales;
import com.smarterp.sales.repository.SalesOrderRepository;
import com.smarterp.sales.service.SalesOrderService;
import com.smarterp.sales.lock.IdempotencyKeyLocker;
import com.smarterp.sales.model.SalesOrder;

import com.smarterp.sales.feign.ResilientRemoteReads;
import com.smarterp.sales.feign.PartnerDto;
import com.smarterp.sales.notifications.OrderConfirmedEvent;
import com.smarterp.sales.notifications.SalesNotificationOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesOrderConfirmationTest {
    @Mock SalesOrderRepository orderRepository;
    @Mock ResilientRemoteReads remoteReads;
    @Mock IdempotencyKeyLocker idempotencyKeyLocker;
    @Mock SalesNotificationOutbox outbox;
    @InjectMocks SalesOrderService service;

    private SalesOrder order;

    @BeforeEach
    void setup() {
        order = new SalesOrder();
        order.setId(10L);
        order.setPartnerId(1L);
        order.setTotalAmount(new BigDecimal("120.00"));
        order.setStatus(SalesOrder.OrderStatus.PENDING);
    }

    @Test
    void confirmsAndQueuesExactlyOneOutboxEvent() {
        when(orderRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        PartnerDto partner = new PartnerDto();
        partner.setId(1L);
        partner.setEmail("contact@atlas.example");
        partner.setName("Atlas SARL");
        partner.setState(1);
        when(remoteReads.partnerForWrite(1L)).thenReturn(partner);
        when(orderRepository.save(order)).thenReturn(order);

        SalesOrder result = service.confirmOrder(10L);

        assertEquals(SalesOrder.OrderStatus.CONFIRMED, result.getStatus());
        ArgumentCaptor<OrderConfirmedEvent> event = ArgumentCaptor.forClass(OrderConfirmedEvent.class);
        verify(outbox).enqueue(event.capture());
        assertEquals("ORDER_CONFIRMED", event.getValue().eventType());
        assertEquals(10L, event.getValue().orderId());
        assertEquals("contact@atlas.example", event.getValue().customerEmail());
        assertEquals(new BigDecimal("120.00"), event.getValue().totalAmount());
    }

    @Test
    void secondConfirmationIsIdempotent() {
        order.setStatus(SalesOrder.OrderStatus.CONFIRMED);
        when(orderRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        assertEquals(SalesOrder.OrderStatus.CONFIRMED, service.confirmOrder(10L).getStatus());
        verifyNoInteractions(remoteReads, outbox);
    }

    @Test
    void suspendedClientNeverGetsEmail() {
        when(orderRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        PartnerDto partner = new PartnerDto();
        partner.setState(0);
        when(remoteReads.partnerForWrite(1L)).thenReturn(partner);
        assertThrows(IllegalArgumentException.class, () -> service.confirmOrder(10L));
        assertEquals(SalesOrder.OrderStatus.PENDING, order.getStatus());
        verifyNoInteractions(outbox);
    }
}
