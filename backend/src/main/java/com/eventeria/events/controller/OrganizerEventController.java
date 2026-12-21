package com.eventeria.events.controller;

import com.eventeria.common.security.AuthenticatedUser;
import com.eventeria.events.dto.EventResponse;
import com.eventeria.events.service.EventService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer/events")
@RequiredArgsConstructor
public class OrganizerEventController {

    private final EventService eventService;

    @GetMapping
    public List<EventResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return eventService.listOwn(user.id());
    }

    @GetMapping("/{id}")
    public EventResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return eventService.getOwn(user.id(), id);
    }
}
