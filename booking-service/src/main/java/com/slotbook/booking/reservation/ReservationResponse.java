package com.slotbook.booking.reservation;

import com.slotbook.booking.resource.Resource;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID resourceId,
        String customerName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String customerEmail,
        ReservationStatus status,
        LocalDateTime createdAt
) {
}
