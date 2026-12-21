package com.smarterp.procurement.controller;

import com.smarterp.procurement.dto.CreatePurchaseOrderRequest;
import com.smarterp.procurement.dto.PurchaseOrderDetailsResponse;
import com.smarterp.procurement.dto.PurchaseOrderResponse;
import com.smarterp.procurement.service.ProcurementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/procurement/orders")
@RequiredArgsConstructor
public class ProcurementController {

    private final ProcurementService service;

    @GetMapping
    public List<PurchaseOrderResponse> list(@RequestParam(required = false) @Positive Long supplierPartnerId) {
        return service.list(supplierPartnerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse create(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse get(@PathVariable @Positive Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/details")
    public PurchaseOrderDetailsResponse getDetails(@PathVariable @Positive Long id) {
        return service.getDetails(id);
    }

    @PostMapping("/{id}/place")
    public PurchaseOrderResponse place(@PathVariable @Positive Long id) {
        return service.place(id);
    }

    @PostMapping("/{id}/receive")
    public PurchaseOrderResponse receive(@PathVariable @Positive Long id) {
        return service.receive(id);
    }

    @PostMapping("/{id}/cancel")
    public PurchaseOrderResponse cancel(@PathVariable @Positive Long id) {
        return service.cancel(id);
    }
}