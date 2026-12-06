package com.smarterp.procurement.service;

import com.smarterp.procurement.dto.CreatePurchaseOrderRequest;
import com.smarterp.procurement.dto.PurchaseOrderLineRequest;
import com.smarterp.procurement.entity.PurchaseOrder;
import com.smarterp.procurement.entity.PurchaseOrderStatus;
import com.smarterp.procurement.feign.PartnerClient;
import com.smarterp.procurement.feign.PartnerDto;
import com.smarterp.procurement.mapper.PurchaseOrderMapper;
import com.smarterp.procurement.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcurementServiceTest {

    private PurchaseOrderRepository repository;
    private PartnerClient partnerClient;
    private ProcurementService service;

    @BeforeEach
    void setUp() {
        repository = mock(PurchaseOrderRepository.class);
        partnerClient = mock(PartnerClient.class);
        service = new ProcurementService(repository, new PurchaseOrderMapper(), partnerClient);
    }

    @Test
    void createRejectsInactiveSupplierBeforeSaving() {
        when(partnerClient.getPartnerById(22L))
                .thenReturn(new PartnerDto(22L, "Suspended Supplier", "supplier@example.test", 0));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(request(22L)));

        assertEquals(422, exception.getStatusCode().value());
        verify(repository, never()).save(any(PurchaseOrder.class));
    }

    @Test
    void createValidatesSupplierAndCalculatesOrderTotal() {
        when(partnerClient.getPartnerById(22L))
                .thenReturn(new PartnerDto(22L, "Active Supplier", "supplier@example.test", 1));
        when(repository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(request(22L));

        assertEquals(new BigDecimal("25.00"), response.totalAmount());
        assertEquals(PurchaseOrderStatus.DRAFT, response.status());
        verify(partnerClient).getPartnerById(22L);
    }

    @Test
    void getDetailsCombinesPurchaseOrderWithSupplierFromPartnerService() {
        PurchaseOrder order = new PurchaseOrder();
        order.setId(5L);
        order.setSupplierPartnerId(22L);
        order.setCurrency("USD");
        order.setTotalAmount(new BigDecimal("25.00"));
        order.setStatus(PurchaseOrderStatus.DRAFT);
        order.setLines(new ArrayList<>());
        when(repository.findWithLinesById(5L)).thenReturn(Optional.of(order));
        when(partnerClient.getPartnerById(22L))
                .thenReturn(new PartnerDto(22L, "Active Supplier", "supplier@example.test", 1));

        var details = service.getDetails(5L);

        assertEquals(5L, details.purchaseOrder().id());
        assertEquals(22L, details.supplier().id());
        assertEquals("Active Supplier", details.supplier().name());
    }

    private CreatePurchaseOrderRequest request(Long supplierPartnerId) {
        return new CreatePurchaseOrderRequest(supplierPartnerId, "USD", null,
                List.of(new PurchaseOrderLineRequest("SKU-1", "Test item", 5, new BigDecimal("5.00"))));
    }
}