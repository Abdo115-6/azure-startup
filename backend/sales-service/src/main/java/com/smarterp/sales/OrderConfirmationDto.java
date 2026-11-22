package com.smarterp.sales;

import java.math.BigDecimal;

/** Returned immediately after DB commit: does not await RabbitMQ or SMTP. */
public record OrderConfirmationDto(Long id, SalesOrder.OrderStatus status,
                                   BigDecimal totalAmount, String notificationStatus) {}
