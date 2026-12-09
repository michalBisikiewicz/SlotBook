package com.slotbook.booking.reservation;

import com.slotbook.booking.exception.*;
import com.slotbook.booking.resource.Resource;
import com.slotbook.booking.resource.ResourceRepository;
import com.slotbook.booking.resource.ResourceResponse;
import com.slotbook.booking.resource.ResourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    private static final Clock FIXED = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneId.of("UTC"));

    @Mock private ReservationRepository reservationRepository;
    @Mock private ResourceRepository resourceRepository;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(reservationRepository, resourceRepository, FIXED);
    }

    private Reservation reservationStartingAt(LocalDateTime start) {
        Resource resource = new Resource("Court", ResourceType.COURT, LocalTime.parse("06:00"),
                LocalTime.parse("22:00"), true);
        return new Reservation(resource, "John Doe", start, start.plusHours(1), "JohnDoe@gmail.com",
                LocalDateTime.of(2026, 11, 30, 9, 0));
    }

    @Test
    void getByIdReturnsReservation() {
        UUID reservationId = UUID.randomUUID();
        Resource resource = new Resource("Court", ResourceType.COURT, LocalTime.parse("06:00"),
                LocalTime.parse("22:00"), true);
        Reservation reservation = new Reservation(
                resource,
                "John Doe",
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 12, 0),
                "johnDoe@gmail.com",
                LocalDateTime.of(2026, 11, 30, 8, 0)
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.getById(reservationId);

        assertEquals("John Doe", response.customerName());
        assertEquals("johnDoe@gmail.com", response.customerEmail());
        assertEquals(ReservationStatus.CONFIRMED, response.status());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), response.startTime());
        assertEquals(LocalDateTime.of(2026, 12, 1, 12, 0), response.endTime());
    }

    @Test
    void getByIdThrowsWhenReservationNotFound() {
        UUID reservationId = UUID.randomUUID();
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.empty());

        assertThrows(ReservationNotFoundException.class, () -> reservationService.getById(reservationId));
    }

    @Test
    void createThrowsWhenStartIsNotInTheFuture() {
        UUID resourceId = UUID.randomUUID();
        Resource resource = new Resource("Court", ResourceType.COURT, LocalTime.parse("10:00"),
                LocalTime.parse("12:00"), true);
        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        ReservationRequest request = new ReservationRequest(
                resourceId,
                "John Doe",
                "johnDoe@gmail.com",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0));

        assertThrows(ReservationInPastException.class, () -> reservationService.create(request));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createSavesReservationWhenStartIsInTheFuture() {
        UUID resourceId = UUID.randomUUID();
        Resource resource = new Resource("Court", ResourceType.COURT, LocalTime.parse("10:00"),
                LocalTime.parse("12:00"), true);
        when(resourceRepository.findById(resourceId)).thenReturn(Optional.of(resource));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ReservationRequest request = new ReservationRequest(
                resourceId,
                "John Doe",
                "johnDoe@gmail.com",
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 12, 0));

        ReservationResponse response = reservationService.create(request);

        assertEquals("John Doe", response.customerName());
        assertEquals("johnDoe@gmail.com", response.customerEmail());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), response.startTime());
        assertEquals(LocalDateTime.of(2026, 12, 1, 12, 0), response.endTime());
        assertEquals(ReservationStatus.CONFIRMED, response.status());
        assertEquals(LocalDateTime.of(2026, 12, 1, 9, 0), response.createdAt());
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void createThrowsWhenResourceNotFound() {
        UUID resourceId = UUID.randomUUID();
        when(resourceRepository.findById(resourceId)).thenReturn(Optional.empty());
        ReservationRequest request = new ReservationRequest(
                resourceId,
                "John Doe",
                "johnDoe@gmail.com",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0));

        assertThrows(ResourceNotFoundException.class, () -> reservationService.create(request));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelThrowsWhenLessThanTwoHoursBeforeStart() {
        UUID reservationId = UUID.randomUUID();
        Reservation reservation = reservationStartingAt(LocalDateTime.of(2026, 12, 1, 10, 59));

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        assertThrows(ReservationCancellationTooLateException.class, () -> reservationService.cancel(reservationId));

        assertEquals(ReservationStatus.CONFIRMED, reservation.getReservationStatus());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelWorksExactlyTwoHoursBeforeStart() {
        UUID reservationId = UUID.randomUUID();
        Reservation reservation = reservationStartingAt(LocalDateTime.of(2026, 12, 1, 11, 0));
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = reservationService.cancel(reservationId);

        assertEquals(ReservationStatus.CANCELLED, response.status());
    }

    @Test
    void cancelThrowsWhenAlreadyCancelled() {
        UUID reservationId = UUID.randomUUID();
        Reservation reservation = reservationStartingAt(LocalDateTime.of(2026, 12, 1, 9, 0));
        reservation.cancel();
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        assertThrows(ReservationAlreadyCancelledException.class, () -> reservationService.cancel(reservationId));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelThrowsWhenReservationDoesNotExist() {
        UUID reservationId = UUID.randomUUID();
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.empty());

        assertThrows(ReservationNotFoundException.class, () -> reservationService.cancel(reservationId));

        verify(reservationRepository, never()).save(any());
    }
}
