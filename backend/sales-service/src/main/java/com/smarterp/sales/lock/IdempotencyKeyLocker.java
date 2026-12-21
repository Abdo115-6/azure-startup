package com.smarterp.sales.lock;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

/**
 * PostgreSQL transaction-scoped advisory lock: protects an idempotency key against
 * parallel requests on different application instances. The DB unique constraint
 * on sales_orders.idempotency_key remains the final safety net.
 *
 * Must be called in the same transaction as the lookup and INSERT.
 */
@Component
public class IdempotencyKeyLocker {
    @PersistenceContext
    private EntityManager entityManager;

    public void lock(String key) {
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(hashtext(:key))")
                .setParameter("key", key)
                .getSingleResult();
    }
}
