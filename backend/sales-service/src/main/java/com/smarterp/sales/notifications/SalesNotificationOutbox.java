package com.smarterp.sales.notifications;

import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Uses the *same database transaction* as the JPA order status update. */
@Repository
@RequiredArgsConstructor
public class SalesNotificationOutbox {
    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper objectMapper;

    public void enqueue(OrderConfirmedEvent event) {
        final String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de sérialiser l'événement", e);
        }
        jdbcTemplate.update("""
                INSERT INTO sales_notification_outbox (event_id, event_type, payload)
                VALUES (?, ?, ?)
                """, event.eventId(), event.eventType(), json);
    }
}
