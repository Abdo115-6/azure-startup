package com.smarterp.sales.notifications;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Producer also declares durable queues, even if the consumer has never started. */
@Configuration
public class NotificationRabbitTopology {
    public static final String EXCHANGE = "smarterp.notifications.exchange";
    public static final String QUEUE = "smarterp.notifications.queue";
    public static final String ROUTING_KEY = "order.confirmed";
    public static final String DLX = "smarterp.notifications.dlx";
    public static final String DLQ = "smarterp.notifications.dlq";
    public static final String DEAD_KEY = "order.confirmed.dead";

    @Bean
    public DirectExchange notificationsExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange notificationsDeadLetterExchange() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    public Queue notificationsQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DEAD_KEY)
                .build();
    }

    @Bean
    public Queue notificationsDeadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding notificationsBinding(@Qualifier("notificationsQueue") Queue notificationsQueue,
                                        @Qualifier("notificationsExchange") DirectExchange notificationsExchange) {
        return BindingBuilder.bind(notificationsQueue).to(notificationsExchange).with(ROUTING_KEY);
    }

    @Bean
    public Binding notificationsDeadLetterBinding(@Qualifier("notificationsDeadLetterQueue") Queue notificationsDeadLetterQueue,
                                                  @Qualifier("notificationsDeadLetterExchange") DirectExchange notificationsDeadLetterExchange) {
        return BindingBuilder.bind(notificationsDeadLetterQueue)
                .to(notificationsDeadLetterExchange).with(DEAD_KEY);
    }
}
