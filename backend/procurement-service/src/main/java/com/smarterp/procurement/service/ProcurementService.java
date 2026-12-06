package com.smarterp.procurement.service;

import com.smarterp.procurement.dto.CreatePurchaseOrderRequest;
import com.smarterp.procurement.dto.PurchaseOrderLineRequest;
import com.smarterp.procurement.dto.PurchaseOrderResponse;
import com.smarterp.procurement.entity.PurchaseOrder;
import com.smarterp.procurement.entity.PurchaseOrderLine;
import com.smarterp.procurement.entity.PurchaseOrderStatus;
import com.smarterp.procurement.mapper.PurchaseOrderMapper;
import com.smarterp.procurement.repository.PurchaseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcurementService {

    private final PurchaseOrderRepository repository;
    private final PurchaseOrderMapper mapper;

    public PurchaseOrderResponse create(CreatePurchaseOrderRequest request) {
        PurchaseOrder order = new PurchaseOrder();
        order.setSupplierPartnerId(request.supplierPartnerId());
        order.setCurrency(request.currency());
        order.setExpectedDeliveryDate(request.expectedDeliveryDate());
        order.setStatus(PurchaseOrderStatus.DRAFT);

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseOrderLineRequest lineRequest : request.lines()) {
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setPurchaseOrder(order);
            line.setProductSku(lineRequest.productSku().trim().toUpperCase(Locale.ROOT));
            line.setDescription(lineRequest.description().trim());
            line.setQuantity(lineRequest.quantity());
            line.setUnitPrice(lineRequest.unitPrice());
            line.setLineTotal(lineRequest.unitPrice().multiply(BigDecimal.valueOf(lineRequest.quantity())));
            order.getLines().add(line);
            total = total.add(line.getLineTotal());
        }
        order.setTotalAmount(total);
        return mapper.toResponse(repository.save(order));
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> list(Long supplierPartnerId) {
        List<PurchaseOrder> orders = supplierPartnerId == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllBySupplierPartnerIdOrderByCreatedAtDesc(supplierPartnerId);
        return orders.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public PurchaseOrderResponse place(Long id) {
        return transition(id, PurchaseOrderStatus.DRAFT, PurchaseOrderStatus.ORDERED);
    }

    public PurchaseOrderResponse receive(Long id) {
        return transition(id, PurchaseOrderStatus.ORDERED, PurchaseOrderStatus.RECEIVED);
    }

    public PurchaseOrderResponse cancel(Long id) {
        PurchaseOrder order = find(id);
        if (order.getStatus() != PurchaseOrderStatus.DRAFT && order.getStatus() != PurchaseOrderStatus.ORDERED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft or ordered purchase orders can be cancelled");
        }
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        return mapper.toResponse(repository.save(order));
    }

    private PurchaseOrderResponse transition(Long id, PurchaseOrderStatus from, PurchaseOrderStatus to) {
        PurchaseOrder order = find(id);
        if (order.getStatus() != from) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Purchase order must be " + from + " before this operation");
        }
        order.setStatus(to);
        return mapper.toResponse(repository.save(order));
    }

    private PurchaseOrder find(Long id) {
        return repository.findWithLinesById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order " + id + " was not found"));
    }
}