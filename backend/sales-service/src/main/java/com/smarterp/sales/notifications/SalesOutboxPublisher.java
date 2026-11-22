package com.smarterp.sales.notifications;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Poller: an order is never published before commit; a broker outage leaves
 * the event PENDING. Publisher confirms protect against silent broker failures.
 * DB+broker are not a distributed transaction: rare duplicate delivery is possible.
 */
@Component
@RequiredArgsConstructor
public class SalesOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(SalesOutboxPublisher.class);
    private final JdbcTemplate jdbcTemplate;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedDelayString = "${smarterp.notification.outbox-poll-ms:2000}")
    @Transactional
    public void publishPending() {
        // SKIP LOCKED prevents another producer instance from sending the same row concurrently.
        List<OutboxRow> rows = jdbcTemplate.query("""
                SELECT id, event_id, payload, attempts
                FROM sales_notification_outbox
                WHERE status = 'PENDING' AND next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY id
                LIMIT 20 FOR UPDATE SKIP LOCKED
                """, (rs, rowNum) -> map(rs));
        for (OutboxRow row : rows) {
            try {
                Message message = MessageBuilder.withBody(row.payload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setMessageId(row.eventId())
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                        .build();
                CorrelationData correlation = new CorrelationData(row.eventId());
                rabbitTemplate.send(NotificationRabbitTopology.EXCHANGE,
                        NotificationRabbitTopology.ROUTING_KEY, message, correlation);
                var confirmation = correlation.getFuture().get(6, TimeUnit.SECONDS);
                if (!confirmation.isAck() || correlation.getReturned() != null) {
                    throw new IllegalStateException("Message non confirmé ou non routable par RabbitMQ");
                }
                jdbcTemplate.update("""
                        UPDATE sales_notification_outbox SET status = 'PUBLISHED',
                        published_at = CURRENT_TIMESTAMP, attempts = attempts + 1, last_error = NULL
                        WHERE id = ?
                        """, row.id());
            } catch (Exception ex) {
                // Bounded exponential delay (max 60s), never lose a PENDING event.
                long delay = Math.min(60, 1L << Math.min(row.attempts() + 1, 6));
                jdbcTemplate.update("""
                        UPDATE sales_notification_outbox SET attempts = attempts + 1,
                        next_attempt_at = CURRENT_TIMESTAMP + (? * INTERVAL '1 second'),
                        last_error = ? WHERE id = ?
                        """, delay, ex.getClass().getSimpleName(), row.id());
                log.warn("RabbitMQ publication deferred for outbox event {}: {}",
                        row.eventId(), ex.getClass().getSimpleName());
            }
        }
    }

    private OutboxRow map(ResultSet rs) throws SQLException {
        return new OutboxRow(rs.getLong("id"), rs.getString("event_id"),
                rs.getString("payload"), rs.getInt("attempts"));
    }

    private record OutboxRow(long id, String eventId, String payload, int attempts) {}
}
