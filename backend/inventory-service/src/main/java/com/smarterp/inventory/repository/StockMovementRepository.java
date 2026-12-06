package com.smarterp.inventory.repository;

import com.smarterp.inventory.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findAllByStockItemIdOrderByCreatedAtDesc(Long stockItemId);
}