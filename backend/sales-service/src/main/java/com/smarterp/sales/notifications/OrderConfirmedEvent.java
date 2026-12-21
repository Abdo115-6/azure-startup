package com.smarterp.sales.notifications;

import java.math.BigDecimal;
import java.time.Instant;

/** Stable JSON contract shared by the producer and notification consumer. */
public record OrderConfirmedEvent(
        String eventId,
        String eventType,
        Long orderId,
        String customerEmail,
        String customerName,
        BigDecimal totalAmount,
        Instant occurredAt) {
}
