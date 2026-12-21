package com.smarterp.procurement.mapper;

import com.smarterp.procurement.dto.PurchaseOrderLineResponse;
import com.smarterp.procurement.dto.PurchaseOrderResponse;
import com.smarterp.procurement.entity.PurchaseOrder;
import org.springframework.stereotype.Component;

@Component
public class PurchaseOrderMapper {

    public PurchaseOrderResponse toResponse(PurchaseOrder order) {
        return new PurchaseOrderResponse(order.getId(), order.getSupplierPartnerId(), order.getCurrency(),
                order.getExpectedDeliveryDate(), order.getTotalAmount(), order.getStatus(),
                order.getLines().stream().map(line -> new PurchaseOrderLineResponse(line.getId(), line.getProductSku(),
                        line.getDescription(), line.getQuantity(), line.getUnitPrice(), line.getLineTotal())).toList(),
                order.getCreatedAt());
    }
}