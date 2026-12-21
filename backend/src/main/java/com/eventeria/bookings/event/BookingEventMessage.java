package com.eventeria.bookings.event;

import java.util.UUID;

/** A validated booking message: the id is the outbox row id, which consumers use to deduplicate. */
public record BookingEventMessage(UUID messageId, BookingEventType type, BookingEventPayload payload) {}
