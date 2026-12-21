package com.eventeria.analytics.dto;

import java.util.List;

public record DashboardSummaryResponse(
        int publishedEvents,
        long ticketsSold,
        long grossCents,
        long cancellations,
        long remainingTickets,
        List<DashboardEventResponse> events) {}
