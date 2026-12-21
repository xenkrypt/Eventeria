package com.eventeria.events.controller;

import com.eventeria.common.dto.PageResponse;
import com.eventeria.common.security.AuthenticatedUser;
import com.eventeria.events.dto.EventRequest;
import com.eventeria.events.dto.EventResponse;
import com.eventeria.events.dto.EventSearchParams;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.service.EventService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public PageResponse<EventResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EventCategory category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return eventService.search(new EventSearchParams(q, category, location, from, to), page, size);
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return eventService.categories();
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable UUID id) {
        return eventService.getPublished(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(
            @AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody EventRequest request) {
        return eventService.create(user.id(), request);
    }

    @PutMapping("/{id}")
    public EventResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody EventRequest request) {
        return eventService.update(user.id(), id, request);
    }

    @PostMapping("/{id}/publish")
    public EventResponse publish(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return eventService.publish(user.id(), id);
    }
}
