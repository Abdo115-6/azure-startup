package com.smarterp.reservation.mapper;

import com.smarterp.reservation.dto.CreateReservationRequest;
import com.smarterp.reservation.dto.ReservationResponse;
import com.smarterp.reservation.entity.Reservation;
import com.smarterp.reservation.entity.ReservationStatus;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public Reservation toEntity(CreateReservationRequest request) {
        Reservation reservation = new Reservation();
        reservation.setResourceCode(request.resourceCode().trim());
        reservation.setPartnerId(request.partnerId());
        reservation.setStartsAt(request.startsAt());
        reservation.setEndsAt(request.endsAt());
        reservation.setNotes(request.notes() == null ? null : request.notes().trim());
        reservation.setStatus(ReservationStatus.RESERVED);
        return reservation;
    }

    public ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getResourceCode(), reservation.getPartnerId(),
                reservation.getStartsAt(), reservation.getEndsAt(), reservation.getNotes(), reservation.getStatus(),
                reservation.getCreatedAt());
    }
}