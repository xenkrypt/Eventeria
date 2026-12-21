package com.eventeria.analytics.dto;

import com.eventeria.bookings.entity.Booking;
import com.eventeria.bookings.entity.BookingStatus;
import java.time.Instant;

/** Deliberately carries the attendee's name only, never the email. */
public record OrganizerBookingResponse(
        String bookingReference,
        String attendeeName,
        int quantity,
        long totalCents,
        BookingStatus status,
        Instant createdAt) {

    public static OrganizerBookingResponse from(Booking booking) {
        return new OrganizerBookingResponse(
                booking.getBookingReference(),
                booking.getUser().getName(),
                booking.getQuantity(),
                booking.getTotalCents(),
                booking.getStatus(),
                booking.getCreatedAt());
    }
}
