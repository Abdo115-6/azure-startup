package com.smarterp.notification.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Same stable JSON schema as sales.notifications.OrderConfirmedEvent. */
public record OrderConfirmedEvent(
        String eventId,
        String eventType,
        Long orderId,
        String customerEmail,
        String customerName,
        BigDecimal totalAmount,
        Instant occurredAt) {
}
