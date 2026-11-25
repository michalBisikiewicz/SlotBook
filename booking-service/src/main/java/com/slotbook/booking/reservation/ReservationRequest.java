package com.slotbook.booking.reservation;

import com.slotbook.booking.resource.Resource;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationRequest(
        @NotNull UUID resourceId,
        @NotBlank String customerName,
        @Email @NotBlank String customerEmail,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime

) {

}
