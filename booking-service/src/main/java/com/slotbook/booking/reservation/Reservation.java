package com.slotbook.booking.reservation;

import com.slotbook.booking.exception.ReservationCancellationTooLateException;
import com.slotbook.booking.resource.Resource;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resource resource;
    @Column(nullable = false)
    private String customerName;
    @Column(nullable = false)
    private LocalDateTime startTime;
    @Column(nullable = false)
    private LocalDateTime endTime;
    @Column(nullable = false)
    private String customerEmail;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus reservationStatus;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Reservation() {}

    public Reservation(Resource resource, String customerName, LocalDateTime startTime, LocalDateTime endTime, String customerEmail, LocalDateTime createdAt) {
        this.resource = resource;
        this.customerName = customerName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.customerEmail = customerEmail;
        this.reservationStatus = ReservationStatus.CONFIRMED;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public Resource getResource() {
        return resource;
    }

    public String getCustomerName() {
        return customerName;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getReservationStatus() {
        return reservationStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public void cancel(LocalDateTime now) {
        if (now.isAfter(startTime.minusHours(2))) {
            throw new ReservationCancellationTooLateException("The reservation cannot be cancel. It is less than 2 hours before reservation.");
        }
        this.reservationStatus = ReservationStatus.CANCELLED;
    }
}
