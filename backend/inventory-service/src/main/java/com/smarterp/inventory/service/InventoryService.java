package com.smarterp.inventory.service;

import com.smarterp.inventory.dto.CreateStockItemRequest;
import com.smarterp.inventory.dto.StockItemResponse;
import com.smarterp.inventory.dto.StockMovementRequest;
import com.smarterp.inventory.dto.StockMovementResponse;
import com.smarterp.inventory.entity.StockItem;
import com.smarterp.inventory.entity.StockMovement;
import com.smarterp.inventory.entity.StockMovementType;
import com.smarterp.inventory.mapper.InventoryMapper;
import com.smarterp.inventory.repository.StockItemRepository;
import com.smarterp.inventory.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryService {

    private final StockItemRepository itemRepository;
    private final StockMovementRepository movementRepository;
    private final InventoryMapper mapper;

    public StockItemResponse createItem(CreateStockItemRequest request) {
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (itemRepository.existsBySkuIgnoreCase(sku)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        }
        StockItem item = new StockItem();
        item.setSku(sku);
        item.setName(request.name().trim());
        item.setUnit(request.unit().trim());
        item.setReorderLevel(request.reorderLevel());
        item.setQuantityOnHand(0);
        return mapper.toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<StockItemResponse> listItems() {
        return itemRepository.findAllByOrderBySkuAsc().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<StockItemResponse> listLowStock() {
        return itemRepository.findAllLowStock().stream()
                .map(mapper::toResponse)
                .toList();
    }

    public StockMovementResponse recordMovement(String sku, StockMovementRequest request) {
        StockItem item = itemRepository.findBySkuIgnoreCase(sku.trim()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock item " + sku + " was not found"));
        int signedQuantity = request.type() == StockMovementType.RECEIPT ? request.quantity() : -request.quantity();
        int updatedQuantity;
        try {
            updatedQuantity = Math.addExact(item.getQuantityOnHand(), signedQuantity);
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Stock quantity is out of range", exception);
        }
        if (updatedQuantity < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Issue exceeds available stock");
        }

        item.setQuantityOnHand(updatedQuantity);
        try {
            itemRepository.saveAndFlush(item);
        } catch (OptimisticLockingFailureException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock changed concurrently; retry the movement", exception);
        }

        StockMovement movement = new StockMovement();
        movement.setStockItem(item);
        movement.setType(request.type());
        movement.setQuantityChange(signedQuantity);
        movement.setReference(request.reference() == null ? null : request.reference().trim());
        return mapper.toResponse(movementRepository.save(movement));
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> listMovements(String sku) {
        StockItem item = itemRepository.findBySkuIgnoreCase(sku.trim()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock item " + sku + " was not found"));
        return movementRepository.findAllByStockItemIdOrderByCreatedAtDesc(item.getId()).stream()
                .map(mapper::toResponse)
                .toList();
    }
}