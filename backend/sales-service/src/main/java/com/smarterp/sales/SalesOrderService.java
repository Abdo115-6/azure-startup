package com.smarterp.sales;

import com.smarterp.common.exception.ResourceNotFoundException;
import com.smarterp.sales.feign.PartnerClient;
import com.smarterp.sales.feign.PartnerDto;
import com.smarterp.sales.feign.ProductClient;
import com.smarterp.sales.notifications.OrderConfirmedEvent;
import com.smarterp.sales.notifications.SalesNotificationOutbox;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SalesOrderService {

    private final SalesOrderRepository salesOrderRepository;
    private final PartnerClient partnerClient;
    private final ProductClient productClient;
    private final SalesNotificationOutbox salesNotificationOutbox;

    @Transactional
    public SalesOrder createOrder(CreateSalesOrderDto request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            throw new IllegalArgumentException("Clé d'idempotence invalide");
        }
        if (salesOrderRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            throw new IllegalArgumentException("Opération déjà traitée");
        }

        PartnerDto partner = partnerClient.getPartnerById(request.getPartnerId());
        if (!Integer.valueOf(1).equals(partner.getState())) {
            throw new IllegalArgumentException("Client suspendu");
        }

        SalesOrder order = new SalesOrder();
        order.setPartnerId(request.getPartnerId());
        order.setIdempotencyKey(idempotencyKey);
        order.setOrderDate(Instant.now());
        order.setStatus(SalesOrder.OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateSalesOrderDto.OrderLineDto requestLine : request.getLines()) {
            ProductDto product = productClient.getProductById(requestLine.getProductId());
            if (product.getStockQuantity() == null
                    || product.getStockQuantity().longValue() < requestLine.getQuantity()) {
                throw new IllegalArgumentException(
                        "Stock insuffisant pour le produit " + requestLine.getProductId());
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(requestLine.getQuantity()));

            SalesOrderLine line = new SalesOrderLine();
            line.setSalesOrder(order);
            line.setProductId(requestLine.getProductId());
            line.setQuantity(requestLine.getQuantity());
            line.setUnitPrice(product.getPrice());
            line.setSubtotal(subtotal);
            order.getLines().add(line);
            total = total.add(subtotal);
        }

        order.setTotalAmount(total);
        return salesOrderRepository.save(order);
    }

    /** The order and its outbox event commit or roll back together. No SMTP call here. */
    @Transactional
    public SalesOrder confirmOrder(Long id) {
        SalesOrder order = salesOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order", id));
        if (order.getStatus() == SalesOrder.OrderStatus.CONFIRMED) {
            return order; // idempotent: never enqueue a second notification
        }
        if (order.getStatus() != SalesOrder.OrderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La commande ne peut plus être confirmée");
        }

        // Confirm using the verified remote partner, snapshot the address in the JSON event.
        PartnerDto partner = partnerClient.getPartnerById(order.getPartnerId());
        if (!Integer.valueOf(1).equals(partner.getState())) {
            throw new IllegalArgumentException("Client suspendu");
        }
        if (partner.getEmail() == null ||
                !partner.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Adresse email du client invalide");
        }

        order.setStatus(SalesOrder.OrderStatus.CONFIRMED);
        salesOrderRepository.save(order);
        salesNotificationOutbox.enqueue(new OrderConfirmedEvent(
                UUID.randomUUID().toString(), "ORDER_CONFIRMED", order.getId(),
                partner.getEmail(), partner.getName(), order.getTotalAmount(), Instant.now()));
        return order;
    }

    @Transactional(readOnly = true)
    public SalesOrderDto getOrderDetail(Long id) {
        SalesOrder order = salesOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order", id));

        PartnerDto partner = partnerClient.getPartnerById(order.getPartnerId());
        SalesOrderDto result = new SalesOrderDto();
        result.setId(order.getId());
        result.setPartnerId(order.getPartnerId());
        result.setPartnerName(partner.getName());
        result.setPartnerEmail(partner.getEmail());
        result.setOrderDate(order.getOrderDate());
        result.setStatus(order.getStatus());
        result.setTotalAmount(order.getTotalAmount());

        for (SalesOrderLine line : order.getLines()) {
            ProductDto product = productClient.getProductById(line.getProductId());
            SalesOrderLineDto lineDto = new SalesOrderLineDto();
            lineDto.setProductId(line.getProductId());
            lineDto.setProductName(product.getName());
            lineDto.setProductDescription(product.getDescription());
            lineDto.setProductSku(product.getSku());
            lineDto.setQuantity(line.getQuantity());
            lineDto.setUnitPrice(line.getUnitPrice());
            lineDto.setSubtotal(line.getSubtotal());
            result.getLines().add(lineDto);
        }
        return result;
    }
}
