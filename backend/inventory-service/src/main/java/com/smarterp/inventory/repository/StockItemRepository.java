package com.smarterp.inventory.repository;

import com.smarterp.inventory.entity.StockItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StockItemRepository extends JpaRepository<StockItem, Long> {
    Optional<StockItem> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);
    List<StockItem> findAllByOrderBySkuAsc();

    @Query("select item from StockItem item where item.quantityOnHand <= item.reorderLevel order by item.quantityOnHand asc")
    List<StockItem> findAllLowStock();
}