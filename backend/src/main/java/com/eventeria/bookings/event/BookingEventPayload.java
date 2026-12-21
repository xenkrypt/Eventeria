package com.eventeria.bookings.event;

import com.eventeria.bookings.entity.Booking;
import java.time.Instant;
import java.util.UUID;

/** Self-contained, so consumers never have to call back into the database. */
public record BookingEventPayload(
        UUID bookingId,
        String bookingReference,
        UUID userId,
        UUID organizerId,
        UUID eventId,
        String eventTitle,
        int quantity,
        long totalCents,
        Instant occurredAt) {

    public static BookingEventPayload from(Booking booking, Instant occurredAt) {
        return new BookingEventPayload(
                booking.getId(),
                booking.getBookingReference(),
                booking.getUser().getId(),
                booking.getEvent().getOrganizer().getId(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                booking.getQuantity(),
                booking.getTotalCents(),
                occurredAt);
    }
}
