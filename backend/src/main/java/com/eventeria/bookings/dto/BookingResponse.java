package com.eventeria.bookings.dto;

import com.eventeria.bookings.entity.Booking;
import com.eventeria.bookings.entity.BookingStatus;
import com.eventeria.events.entity.Event;
import java.time.Instant;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        String bookingReference,
        BookingStatus status,
        int quantity,
        long totalCents,
        Instant createdAt,
        Instant cancelledAt,
        boolean cancellable,
        Instant cancellableUntil,
        EventSummary event) {

    public record EventSummary(UUID id, String title, Instant startsAt, String location, String posterUrl) {

        static EventSummary from(Event event) {
            return new EventSummary(
                    event.getId(), event.getTitle(), event.getStartsAt(), event.getLocation(), event.getPosterUrl());
        }
    }

    public static BookingResponse from(Booking booking, boolean cancellable, Instant cancellableUntil) {
        return new BookingResponse(
                booking.getId(),
                booking.getBookingReference(),
                booking.getStatus(),
                booking.getQuantity(),
                booking.getTotalCents(),
                booking.getCreatedAt(),
                booking.getCancelledAt(),
                cancellable,
                cancellableUntil,
                EventSummary.from(booking.getEvent()));
    }
}
