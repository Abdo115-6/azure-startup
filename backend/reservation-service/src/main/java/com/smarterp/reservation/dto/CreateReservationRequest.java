package com.smarterp.reservation.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateReservationRequest(
        @NotBlank @Size(max = 100) String resourceCode,
        @NotNull @Positive Long partnerId,
        @NotNull @Future Instant startsAt,
        @NotNull @Future Instant endsAt,
        @Size(max = 1000) String notes) {
}