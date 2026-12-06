package com.smarterp.inventory.controller;

import com.smarterp.inventory.dto.CreateStockItemRequest;
import com.smarterp.inventory.dto.StockItemResponse;
import com.smarterp.inventory.dto.StockMovementRequest;
import com.smarterp.inventory.dto.StockMovementResponse;
import com.smarterp.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService service;

    @GetMapping("/items")
    public List<StockItemResponse> listItems() {
        return service.listItems();
    }

    @GetMapping("/items/low-stock")
    public List<StockItemResponse> listLowStock() {
        return service.listLowStock();
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public StockItemResponse createItem(@Valid @RequestBody CreateStockItemRequest request) {
        return service.createItem(request);
    }

    @GetMapping("/items/{sku}/movements")
    public List<StockMovementResponse> listMovements(@PathVariable String sku) {
        return service.listMovements(sku);
    }

    @PostMapping("/items/{sku}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse recordMovement(
            @PathVariable String sku,
            @Valid @RequestBody StockMovementRequest request) {
        return service.recordMovement(sku, request);
    }
}