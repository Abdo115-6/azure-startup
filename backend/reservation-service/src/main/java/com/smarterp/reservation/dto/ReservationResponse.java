package com.smarterp.reservation.dto;

import com.smarterp.reservation.entity.ReservationStatus;

import java.time.Instant;

public record ReservationResponse(
        Long id,
        String resourceCode,
        Long partnerId,
        Instant startsAt,
        Instant endsAt,
        String notes,
        ReservationStatus status,
        Instant createdAt) {
}