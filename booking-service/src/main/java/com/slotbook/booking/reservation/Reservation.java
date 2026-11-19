package com.slotbook.booking.reservation;

import com.slotbook.booking.resource.Resource;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne
    private Resource resource;
    private String customerName;
    private LocalDateTime start;
    private LocalDateTime end;

    protected Reservation() {}

    public Reservation(Resource resource, String customerName, LocalDateTime start, LocalDateTime end) {
        this.resource = resource;
        this.customerName = customerName;
        this.start = start;
        this.end = end;
    }

    public UUID getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }
}
