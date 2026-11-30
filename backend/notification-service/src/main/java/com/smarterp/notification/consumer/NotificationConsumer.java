package com.smarterp.notification.consumer;

import com.smarterp.notification.config.NotificationRabbitTopology;
import com.smarterp.notification.dto.OrderConfirmedEvent;
import com.smarterp.notification.service.NotificationEmailService;
import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;


/** Acknowledges only on successful SMTP send; failures are retried then dead-lettered. */
@Component
@RequiredArgsConstructor
public class NotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);
    private final JsonMapper objectMapper;
    private final NotificationEmailService emailService;

    @RabbitListener(queues = NotificationRabbitTopology.QUEUE)
    public void onMessage(Message message) throws Exception {
        OrderConfirmedEvent event = objectMapper.readValue(message.getBody(), OrderConfirmedEvent.class);
        emailService.sendOrderConfirmed(event);
        log.info("Order notification delivered for eventId={} orderId={}", event.eventId(), event.orderId());
    }
}
