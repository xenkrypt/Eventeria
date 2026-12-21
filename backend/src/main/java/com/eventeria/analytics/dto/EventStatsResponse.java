package com.eventeria.analytics.dto;

import com.eventeria.events.entity.EventStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Sales figures come from the asynchronous read model; {@code remainingTickets} is read live from inventory. */
public record EventStatsResponse(
        UUID eventId,
        String title,
        EventStatus status,
        int capacity,
        long ticketsSold,
        long grossCents,
        int confirmations,
        int cancellations,
        int remainingTickets,
        double soldPercent,
        Instant statsUpdatedAt,
        List<DailySalesResponse> dailySales) {}
