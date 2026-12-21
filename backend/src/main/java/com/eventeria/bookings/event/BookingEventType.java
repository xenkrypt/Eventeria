package com.eventeria.bookings.event;

import java.util.Arrays;
import java.util.Optional;

public enum BookingEventType {
    BOOKING_CONFIRMED("BookingConfirmed"),
    BOOKING_CANCELLED("BookingCancelled");

    private final String value;

    BookingEventType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<BookingEventType> fromValue(String value) {
        return Arrays.stream(values()).filter(type -> type.value.equals(value)).findFirst();
    }
}
