package com.smarterp.sales.controller;

import com.smarterp.sales.dto.CreateSalesOrderDto;
import com.smarterp.sales.dto.OrderConfirmationDto;
import com.smarterp.sales.model.SalesOrder;
import com.smarterp.sales.dto.SalesOrderDto;
import com.smarterp.sales.service.SalesOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    @GetMapping("/new")
    public Map<String, Object> createOrderExample() {
        return demoCreatePayload();
    }

    @GetMapping("/demo/new")
    public Map<String, Object> demoCreatePayload() {
        return Map.of(
                "headers", Map.of("idempotencyKey", "demo-order-" + System.currentTimeMillis()),
                "body", Map.of(
                        "partnerId", 16110,
                        "lines", java.util.List.of(Map.of("productId", 1, "quantity", 1))
                )
        );
    }

    @PostMapping("/new")
    public ResponseEntity<SalesOrderDto> createOrder(
            @Valid @RequestBody CreateSalesOrderDto request,
            @NotBlank @Size(max = 255)
            @RequestHeader(name = "idempotencyKey") String idempotencyKey) {
        SalesOrder order = salesOrderService.createOrder(request, idempotencyKey);
        SalesOrderDto dto = salesOrderService.getOrderDetail(order.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    /** Confirms the order; returns before asynchronous email delivery. */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderConfirmationDto> confirm(@PathVariable Long id) {
        SalesOrder order = salesOrderService.confirmOrder(id);
        return ResponseEntity.ok(new OrderConfirmationDto(
                order.getId(), order.getStatus(), order.getTotalAmount(), "ACCEPTED"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalesOrderDto> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderDetail(id));
    }

    @GetMapping("/demo/{id}")
    public SalesOrderDto demoOrderDetail(@PathVariable Long id) {
        return salesOrderService.getOrderDetail(id);
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<SalesOrderDto> getOrderDetail(@PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderDetail(id));
    }
}
