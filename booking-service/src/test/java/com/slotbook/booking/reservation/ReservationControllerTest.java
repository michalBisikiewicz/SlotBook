package com.slotbook.booking.reservation;


import com.slotbook.booking.exception.ReservationAlreadyCancelledException;
import com.slotbook.booking.exception.ReservationCancellationTooLateException;
import com.slotbook.booking.exception.ReservationNotFoundException;
import com.slotbook.booking.resource.ResourceRequest;
import com.slotbook.booking.resource.ResourceResponse;
import com.slotbook.booking.resource.ResourceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.isA;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@WebMvcTest(ReservationController.class)
public class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationService reservationService;

    @Test
    void returnsReservationById() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse response = new ReservationResponse(
                reservationId,
                resourceId,
                "John Doe",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0),
                "johnDoe@gmail.com",
                ReservationStatus.CONFIRMED,
                LocalDateTime.of(2026, 11, 30, 12, 0));

        when(reservationService.getById(reservationId)).thenReturn(response);
        mockMvc.perform(get("/api/reservations/{id}", reservationId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("John Doe"));
    }

    @Test
    void createReturnsCreatedReservation() throws Exception {
        UUID resourceId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        String body = """
                {
                  "resourceId": "%s",
                  "customerName": "John Doe",
                  "customerEmail": "JohnDoe@gmail.com",
                  "startTime": "2026-12-01T09:00:00",
                  "endTime": "2026-12-01T10:00:00"
                }
                """.formatted(resourceId);
        when(reservationService.create(new ReservationRequest(
                resourceId,
                "John Doe",
                "JohnDoe@gmail.com",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0)
        )))
                .thenReturn(new ReservationResponse(
                        reservationId,
                        resourceId,
                        "John Doe",
                        LocalDateTime.of(2026, 12, 1, 9, 0),
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        "JohnDoe@gmail.com",
                        ReservationStatus.CONFIRMED,
                        LocalDateTime.of(2026, 11, 30, 12, 0)));

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("John Doe"))
                .andExpect(header().string("Location", endsWith("/api/reservations/" + reservationId)));
    }

    @Test
    void returnsNotFoundWhenReservationDoesNotExist() throws Exception {
        UUID reservationId = UUID.randomUUID();
        when(reservationService.getById(reservationId))
                .thenThrow(new ReservationNotFoundException("Reservation not found: " + reservationId));

        mockMvc.perform(get("/api/reservations/{id}", reservationId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Reservation not found: " + reservationId));
    }

    @Test
    void cancelReturnsCancelledReservation() throws Exception {
        UUID reservationId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        ReservationResponse response = new ReservationResponse(
                reservationId,
                resourceId,
                "John Doe",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0),
                "johnDoe@gmail.com",
                ReservationStatus.CANCELLED,
                LocalDateTime.of(2026, 11, 30, 12, 0));
        when(reservationService.cancel(reservationId)).thenReturn(response);

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(ReservationStatus.CANCELLED.name()));

        verify(reservationService).cancel(reservationId);
    }

    @Test
    void cancelReturnsConflictWhenAlreadyCancelled() throws Exception {
        UUID reservationId = UUID.randomUUID();
        when(reservationService.cancel(reservationId))
                .thenThrow(new ReservationAlreadyCancelledException("Reservation is already cancelled: " + reservationId));

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Reservation is already cancelled: " + reservationId));
    }

    @Test
    void cancelReturnsUnprocessableWhenLessThanTwoHoursBeforeStart() throws Exception {
        UUID reservationId = UUID.randomUUID();
        when(reservationService.cancel(reservationId))
                .thenThrow(new ReservationCancellationTooLateException("Reservation can be cancelled at most 2 hours before start: " + reservationId));

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value("Reservation can be cancelled at most 2 hours before start: " + reservationId));
    }

    @Test
    void cancelReturnsNotFoundWhenReservationDoesNotExist() throws Exception {
        UUID reservationId = UUID.randomUUID();
        when(reservationService.cancel(reservationId))
                .thenThrow(new ReservationNotFoundException("Reservation not found: " + reservationId));

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Reservation not found: " + reservationId));
    }

    @Test
    void createReturnsBadRequestWhenCustomerNameIsBlank() throws Exception {
        String body = """
                {
                  "resourceId": "%s",
                  "customerName": "",
                  "customerEmail": "JohnDoe@gmail.com",
                  "startTime": "2026-12-01T09:00:00",
                  "endTime": "2026-12-01T10:00:00"
                }
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("customerName: must not be blank"));
    }

    @Test
    void createReturnsBadRequestWhenCustomerEmailIsMissing() throws Exception {
        String body = """
                {
                  "resourceId": "%s",
                  "customerName": "John Doe",
                  "startTime": "2026-12-01T09:00:00",
                  "endTime": "2026-12-01T10:00:00"
                }
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("customerEmail: must not be blank"));
    }

    @Test
    void createReturnsBadRequestWhenStartTimeIsMissing() throws Exception {
        String body = """
                {
                  "resourceId": "%s",
                  "customerName": "John Doe",
                  "customerEmail": "JohnDoe@gmail.com",
                  "endTime": "2026-12-01T10:00:00"
                }
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("startTime: must not be null"));
    }

    @Test
    void createReturnsBadRequestWhenCustomerEmailFormatIsNotValid() throws Exception {
        String body = """
                {
                  "resourceId": "%s",
                  "customerName": "John Doe",
                  "customerEmail": "JohnDoe.gmail.com",
                  "startTime": "2026-12-01T09:00:00",
                  "endTime": "2026-12-01T10:00:00"
                }
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("customerEmail: must be a well-formed email address"));
    }
}