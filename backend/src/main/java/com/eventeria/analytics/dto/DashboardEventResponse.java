package com.eventeria.analytics.dto;

import com.eventeria.events.entity.EventStatus;
import java.time.Instant;
import java.util.UUID;

public record DashboardEventResponse(
        UUID id,
        String title,
        EventStatus status,
        Instant startsAt,
        int capacity,
        long ticketsSold,
        long grossCents,
        int remainingTickets) {}
