package com.slotbook.booking.reservation;

import com.slotbook.booking.exception.*;
import com.slotbook.booking.resource.Resource;
import com.slotbook.booking.resource.ResourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;


@Service
public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final ResourceRepository resourceRepository;
    private final Clock clock;


    public ReservationService(ReservationRepository reservationRepository, ResourceRepository resourceRepository, Clock clock) {
        this.reservationRepository = reservationRepository;
        this.resourceRepository = resourceRepository;
        this.clock = clock;
    }

    @Transactional
    public ReservationResponse create(ReservationRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);

        Resource resource = resourceRepository.findById(request.resourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found " + request.resourceId()));

        if (!request.startTime().isAfter(now)) {
            throw new ReservationInPastException("Reservation must start in the future");
        }

        Reservation saved = reservationRepository.save(
                new Reservation(resource, request.customerName(), request.startTime(), request.endTime(),
                        request.customerEmail(), now));
        return toResponse(saved);
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getResource().getId(), reservation.getCustomerName(),
                reservation.getStartTime(), reservation.getEndTime(), reservation.getCustomerEmail(), reservation.getReservationStatus(), reservation.getCreatedAt());
    }

    @Transactional
    public ReservationResponse cancel(UUID id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ReservationNotFoundException("Reservation not found: " + id));
        LocalDateTime now = LocalDateTime.now(clock);

        if (reservation.getReservationStatus() == ReservationStatus.CANCELLED) {
            throw new ReservationAlreadyCancelledException("Reservation is already cancelled: " + id);
        }
        if (now.isAfter(reservation.getStartTime().minusHours(2))) {
            throw new ReservationCancellationTooLateException("Reservation can be cancelled at most 2 hours before start: " + id);
        }

        reservation.cancel();
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    public ReservationResponse getById(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ReservationNotFoundException("Reservation not found: " + reservationId));
    }
}
