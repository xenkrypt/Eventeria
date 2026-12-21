package com.eventeria.inventory.dto;

import com.eventeria.inventory.entity.Reservation;
import com.eventeria.inventory.entity.ReservationStatus;
import java.time.Instant;
import java.util.UUID;

public record ReservationResponse(
        UUID id, UUID eventId, int quantity, ReservationStatus status, Instant expiresAt, long totalCents) {

    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getEvent().getId(),
                reservation.getQuantity(),
                reservation.getStatus(),
                reservation.getExpiresAt(),
                (long) reservation.getEvent().getPriceCents() * reservation.getQuantity());
    }
}
