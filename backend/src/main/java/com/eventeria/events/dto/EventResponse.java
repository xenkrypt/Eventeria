package com.eventeria.events.dto;

import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.entity.EventStatus;
import java.time.Instant;
import java.util.UUID;

public record EventResponse(
        UUID id,
        UUID organizerId,
        String title,
        String description,
        EventCategory category,
        String location,
        Instant startsAt,
        String posterUrl,
        int priceCents,
        int capacity,
        EventStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getOrganizer().getId(),
                event.getTitle(),
                event.getDescription(),
                event.getCategory(),
                event.getLocation(),
                event.getStartsAt(),
                event.getPosterUrl(),
                event.getPriceCents(),
                event.getCapacity(),
                event.getStatus(),
                event.getCreatedAt(),
                event.getUpdatedAt());
    }
}
