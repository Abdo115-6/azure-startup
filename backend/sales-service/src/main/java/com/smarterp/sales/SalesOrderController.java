package com.smarterp.sales;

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

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    @PostMapping("/new")
    public ResponseEntity<SalesOrderDto> createOrder(
            @Valid @RequestBody CreateSalesOrderDto request,
            @NotBlank @Size(max = 255)
            @RequestHeader(name = "idempotencyKey") String idempotencyKey) {
        SalesOrder order = salesOrderService.createOrder(request, idempotencyKey);
        SalesOrderDto dto = salesOrderService.getOrderDetail(order.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalesOrderDto> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderDetail(id));
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<SalesOrderDto> getOrderDetail(@PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderDetail(id));
    }
}
