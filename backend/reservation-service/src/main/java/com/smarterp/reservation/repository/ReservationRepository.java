package com.smarterp.reservation.repository;

import com.smarterp.reservation.entity.Reservation;
import com.smarterp.reservation.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByResourceCodeIgnoreCaseAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
            String resourceCode,
            ReservationStatus status,
            Instant requestedEnd,
            Instant requestedStart);

    List<Reservation> findAllByOrderByStartsAtAsc();

    List<Reservation> findAllByPartnerIdOrderByStartsAtAsc(Long partnerId);
}