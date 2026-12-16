package com.smarterp.sales.service;

import com.smarterp.common.exception.ResourceNotFoundException;
import com.smarterp.sales.dto.CreateSalesOrderDto;
import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.dto.SalesDashboardResponse;
import com.smarterp.sales.dto.SalesOrderDto;
import com.smarterp.sales.dto.SalesOrderLineDto;
import com.smarterp.sales.exception.IdempotencyConflictException;
import com.smarterp.sales.lock.IdempotencyKeyLocker;
import com.smarterp.sales.model.SalesOrder;
import com.smarterp.sales.model.SalesOrderLine;
import com.smarterp.sales.repository.SalesOrderRepository;
import com.smarterp.sales.feign.PartnerDto;
import com.smarterp.sales.feign.ResilientRemoteReads;
import com.smarterp.sales.notifications.OrderConfirmedEvent;
import com.smarterp.sales.notifications.SalesNotificationOutbox;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SalesOrderService {
    private final SalesOrderRepository salesOrderRepository;
    private final ResilientRemoteReads remoteReads;
    private final IdempotencyKeyLocker idempotencyKeyLocker;
    private final SalesNotificationOutbox salesNotificationOutbox;

    private record ProductQuantity(Long productId, Integer quantity) {}

    /**
     * Replaying the same key + business payload returns the original order
     * (and the original 201 HTTP response), with no second INSERT or remote call.
     * The PostgreSQL advisory lock serializes concurrent requests for the key.
     */
    @Transactional
    public SalesOrder createOrder(CreateSalesOrderDto request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            throw new IllegalArgumentException("Clé d'idempotence invalide");
        }
        String key = idempotencyKey.trim();
        idempotencyKeyLocker.lock(key);

        var previous = salesOrderRepository.findByIdempotencyKey(key);
        if (previous.isPresent()) {
            SalesOrder existing = previous.get();
            if (!sameRequest(existing, request)) {
                throw new IdempotencyConflictException(
                        "Cette clé d'idempotence a déjà été utilisée avec une demande différente");
            }
            return existing;
        }

        PartnerDto partner = remoteReads.partnerForWrite(request.getPartnerId());
        if (!Integer.valueOf(1).equals(partner.getState())) {
            throw new IllegalArgumentException("Client suspendu");
        }

        SalesOrder order = new SalesOrder();
        order.setPartnerId(request.getPartnerId());
        order.setIdempotencyKey(key);
        order.setOrderDate(Instant.now());
        order.setStatus(SalesOrder.OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateSalesOrderDto.OrderLineDto requestLine : request.getLines()) {
            ProductDto product = remoteReads.productForWrite(requestLine.getProductId());
            if (product.getStockQuantity() == null
                    || product.getStockQuantity().longValue() < requestLine.getQuantity()) {
                throw new IllegalArgumentException(
                        "Stock insuffisant pour le produit " + requestLine.getProductId());
            }
            if (product.getPrice() == null) {
                throw new IllegalArgumentException("Prix du produit indisponible");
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

    /** Compare persisted business lines, not volatile prices or timestamps. */
    private boolean sameRequest(SalesOrder existing, CreateSalesOrderDto request) {
        if (!Objects.equals(existing.getPartnerId(), request.getPartnerId())) return false;
        Map<ProductQuantity, Integer> oldLines = new HashMap<>();
        for (SalesOrderLine line : existing.getLines()) {
            oldLines.merge(new ProductQuantity(line.getProductId(), line.getQuantity()), 1, Integer::sum);
        }
        Map<ProductQuantity, Integer> newLines = new HashMap<>();
        for (CreateSalesOrderDto.OrderLineDto line : request.getLines()) {
            newLines.merge(new ProductQuantity(line.getProductId(), line.getQuantity()), 1, Integer::sum);
        }
        return oldLines.equals(newLines);
    }

    /** Preserve V5 atomic order-confirmation + outbox behavior. */
    @Transactional
    public SalesOrder confirmOrder(Long id) {
        SalesOrder order = salesOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order", id));
        if (order.getStatus() == SalesOrder.OrderStatus.CONFIRMED) {
            return order;
        }
        if (order.getStatus() != SalesOrder.OrderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La commande ne peut plus être confirmée");
        }

        PartnerDto partner = remoteReads.partnerForWrite(order.getPartnerId());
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

    /** Full detail with two resilient Feign reads. Quota exhaustion -> local-only. */
    @RateLimiter(name = "order-details", fallbackMethod = "localDetailFallback")
    @Transactional(readOnly = true)
    public SalesOrderDto getOrderDetail(Long id) {
        SalesOrder order = findOrderWithLines(id);
        SalesOrderDto result = localDto(order);
        PartnerDto partner = remoteReads.partnerForRead(order.getPartnerId());
        result.setPartnerName(partner.getName());
        result.setPartnerEmail(partner.getEmail());
        for (SalesOrderLineDto lineDto : result.getLines()) {
            ProductDto product = remoteReads.productForRead(lineDto.getProductId());
            lineDto.setProductName(product.getName());
            lineDto.setProductDescription(product.getDescription());
            lineDto.setProductSku(product.getSku());
        }
        return result;
    }

    /** Run via RateLimiter fallback, without any remote call or lazy loading. */
    public SalesOrderDto localDetailFallback(Long id, RequestNotPermitted ignored) {
        return localDto(findOrderWithLines(id));
    }

    private SalesOrder findOrderWithLines(Long id) {
        return salesOrderRepository.findWithLinesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order", id));
    }

    private SalesOrderDto localDto(SalesOrder order) {
        SalesOrderDto dto = new SalesOrderDto();
        dto.setId(order.getId());
        dto.setPartnerId(order.getPartnerId());
        dto.setOrderDate(order.getOrderDate());
        dto.setStatus(order.getStatus());
        dto.setTotalAmount(order.getTotalAmount());
        for (SalesOrderLine line : order.getLines()) {
            SalesOrderLineDto lineDto = new SalesOrderLineDto();
            lineDto.setProductId(line.getProductId());
            lineDto.setQuantity(line.getQuantity());
            lineDto.setUnitPrice(line.getUnitPrice());
            lineDto.setSubtotal(line.getSubtotal());
            dto.getLines().add(lineDto);
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public SalesDashboardResponse getDashboard() {
        return new SalesDashboardResponse(
                salesOrderRepository.count(),
                salesOrderRepository.countByStatus(SalesOrder.OrderStatus.PENDING),
                salesOrderRepository.countByStatus(SalesOrder.OrderStatus.CONFIRMED),
                salesOrderRepository.countByStatus(SalesOrder.OrderStatus.CANCELLED),
                salesOrderRepository.totalOrderAmount());
    }
}
