package com.smarterp.reservation.event;

import java.time.Instant;

public record ReservationCreatedEvent(Long reservationId, String resourceCode, Long partnerId, Instant startsAt, Instant endsAt) {
}