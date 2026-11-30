package com.smarterp.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class CreateSalesOrderDto {

    @NotNull
    private Long partnerId;

    @Valid
    @NotEmpty
    private List<OrderLineDto> lines = new ArrayList<>();

    @Getter
    @Setter
    public static class OrderLineDto {
        @NotNull
        private Long productId;

        @NotNull
        @Positive
        private Integer quantity;
    }
}
