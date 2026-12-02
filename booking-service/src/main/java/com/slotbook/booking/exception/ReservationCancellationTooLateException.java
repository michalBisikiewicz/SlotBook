package com.slotbook.booking.exception;

public class ReservationCancellationTooLateException extends RuntimeException {
    public ReservationCancellationTooLateException(String message) {
        super(message);
    }
}
