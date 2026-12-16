package com.smarterp.sales.repository;

import com.smarterp.sales.model.SalesOrder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    Optional<SalesOrder> findByIdempotencyKey(String idempotencyKey);

    @Query("select distinct o from SalesOrder o left join fetch o.lines where o.id = :id")
    Optional<SalesOrder> findWithLinesById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from SalesOrder o where o.id = :id")
    Optional<SalesOrder> findByIdForUpdate(@Param("id") Long id);

    @Query("select sum(o.totalAmount) from SalesOrder o where o.status = :status")
    BigDecimal sumOrderAmountsByStatus(@Param("status") String status);

    @Query("select o.status, count(o) from SalesOrder o group by o.status")
    List<Object[]> countOrdersByStatus();

    long countByStatus(SalesOrder.OrderStatus status);

    @Query("select coalesce(sum(o.totalAmount), 0) from SalesOrder o")
    BigDecimal totalOrderAmount();
}
