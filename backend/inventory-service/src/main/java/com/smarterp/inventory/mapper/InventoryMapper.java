package com.smarterp.inventory.mapper;

import com.smarterp.inventory.dto.StockItemResponse;
import com.smarterp.inventory.dto.StockMovementResponse;
import com.smarterp.inventory.entity.StockItem;
import com.smarterp.inventory.entity.StockMovement;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {

    public StockItemResponse toResponse(StockItem item) {
        return new StockItemResponse(item.getId(), item.getSku(), item.getName(), item.getUnit(),
                item.getQuantityOnHand(), item.getReorderLevel(), item.getQuantityOnHand() <= item.getReorderLevel(),
                item.getCreatedAt());
    }

    public StockMovementResponse toResponse(StockMovement movement) {
        return new StockMovementResponse(movement.getId(), movement.getStockItem().getSku(), movement.getType(),
                movement.getQuantityChange(), movement.getReference(), movement.getCreatedAt());
    }
}