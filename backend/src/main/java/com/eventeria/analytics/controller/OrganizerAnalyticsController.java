package com.eventeria.analytics.controller;

import com.eventeria.analytics.dto.DashboardSummaryResponse;
import com.eventeria.analytics.dto.EventStatsResponse;
import com.eventeria.analytics.dto.OrganizerBookingResponse;
import com.eventeria.analytics.service.OrganizerAnalyticsService;
import com.eventeria.common.dto.PageResponse;
import com.eventeria.common.security.AuthenticatedUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer")
@RequiredArgsConstructor
public class OrganizerAnalyticsController {

    private final OrganizerAnalyticsService analytics;

    @GetMapping("/dashboard/summary")
    public DashboardSummaryResponse summary(@AuthenticationPrincipal AuthenticatedUser user) {
        return analytics.summary(user.id());
    }

    @GetMapping("/events/{id}/stats")
    public EventStatsResponse stats(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam(required = false) Integer days) {
        return analytics.eventStats(user.id(), id, days);
    }

    @GetMapping("/events/{id}/bookings")
    public PageResponse<OrganizerBookingResponse> bookings(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return analytics.bookings(user.id(), id, page, size);
    }
}
