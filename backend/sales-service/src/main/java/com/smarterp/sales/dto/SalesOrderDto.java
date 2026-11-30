package com.smarterp.sales.dto;

import com.smarterp.sales.model.SalesOrder;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class SalesOrderDto {
    private Long id;
    private Long partnerId;
    private String partnerName;
    private String partnerEmail;
    private Instant orderDate;
    private SalesOrder.OrderStatus status;
    private BigDecimal totalAmount;
    private List<SalesOrderLineDto> lines = new ArrayList<>();
}
