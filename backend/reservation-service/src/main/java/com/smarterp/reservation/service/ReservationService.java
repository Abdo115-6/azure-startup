package com.smarterp.reservation.service;

import com.smarterp.reservation.dto.CreateReservationRequest;
import com.smarterp.reservation.dto.ReservationResponse;
import com.smarterp.reservation.entity.Reservation;
import com.smarterp.reservation.entity.ReservationStatus;
import com.smarterp.reservation.event.ReservationCreatedEvent;
import com.smarterp.reservation.mapper.ReservationMapper;
import com.smarterp.reservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ReservationService {

    private final ReservationRepository repository;
    private final ReservationMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public ReservationResponse create(CreateReservationRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation end must be after its start");
        }
        boolean overlaps = repository.existsByResourceCodeIgnoreCaseAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                request.resourceCode().trim(), ReservationStatus.RESERVED, request.endsAt(), request.startsAt());
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resource is already reserved for that time");
        }

        Reservation reservation;
        try {
            reservation = repository.saveAndFlush(mapper.toEntity(request));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resource is already reserved for that time", exception);
        }
        eventPublisher.publishEvent(new ReservationCreatedEvent(reservation.getId(), reservation.getResourceCode(),
                reservation.getPartnerId(), reservation.getStartsAt(), reservation.getEndsAt()));
        return mapper.toResponse(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> list(Long partnerId) {
        List<Reservation> reservations = partnerId == null
                ? repository.findAllByOrderByStartsAtAsc()
                : repository.findAllByPartnerIdOrderByStartsAtAsc(partnerId);
        return reservations.stream().map(mapper::toResponse).toList();
    }

    public ReservationResponse cancel(Long id) {
        Reservation reservation = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation " + id + " was not found"));
        reservation.setStatus(ReservationStatus.CANCELLED);
        return mapper.toResponse(repository.save(reservation));
    }
}