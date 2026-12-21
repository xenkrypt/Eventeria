package com.eventeria.events.service;

import com.eventeria.auth.repository.UserRepository;
import com.eventeria.common.dto.PageResponse;
import com.eventeria.common.exception.BadRequestException;
import com.eventeria.common.exception.ConflictException;
import com.eventeria.common.exception.ForbiddenOperationException;
import com.eventeria.common.exception.ResourceNotFoundException;
import com.eventeria.events.dto.EventRequest;
import com.eventeria.events.dto.EventResponse;
import com.eventeria.events.dto.EventSearchParams;
import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.entity.EventStatus;
import com.eventeria.events.repository.EventRepository;
import com.eventeria.events.repository.EventSpecifications;
import com.eventeria.inventory.service.InventoryService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EventService {

    private static final int MAX_PAGE_SIZE = 50;

    private final EventRepository events;
    private final UserRepository users;
    private final InventoryService inventory;
    private final Clock clock;

    public List<String> categories() {
        return Arrays.stream(EventCategory.values()).map(Enum::name).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> search(EventSearchParams params, int page, int size) {
        if (params.from() != null && params.to() != null && params.from().isAfter(params.to())) {
            throw new BadRequestException("'from' must not be after 'to'");
        }
        Specification<Event> spec = Specification
                .where(EventSpecifications.hasStatus(EventStatus.PUBLISHED))
                .and(EventSpecifications.startsAfter(clock.instant()))
                .and(EventSpecifications.titleContains(params.q()))
                .and(EventSpecifications.hasCategory(params.category()))
                .and(EventSpecifications.locationContains(params.location()))
                .and(EventSpecifications.startsOnOrAfter(startOfDay(params.from())))
                .and(EventSpecifications.startsBefore(startOfDay(plusOneDay(params.to()))));
        var pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("startsAt").ascending().and(Sort.by("id")));
        Page<Event> result = events.findAll(spec, pageable);
        Map<UUID, Integer> available = availability(result.getContent());
        return PageResponse.from(result.map(event -> EventResponse.from(event, available.get(event.getId()))));
    }

    @Transactional(readOnly = true)
    public EventResponse getPublished(UUID id) {
        return events.findById(id)
                .filter(event -> event.getStatus() == EventStatus.PUBLISHED)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listOwn(UUID organizerId) {
        List<Event> own = events.findByOrganizerIdOrderByUpdatedAtDesc(organizerId);
        Map<UUID, Integer> available = availability(own);
        return own.stream().map(event -> EventResponse.from(event, available.get(event.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getOwn(UUID organizerId, UUID id) {
        return toResponse(loadOwned(organizerId, id));
    }

    @Transactional
    public EventResponse create(UUID organizerId, EventRequest request) {
        Event event = Event.builder()
                .organizer(users.getReferenceById(organizerId))
                .status(EventStatus.DRAFT)
                .build();
        apply(event, request);
        return EventResponse.from(events.save(event), null);
    }

    @Transactional
    public EventResponse update(UUID organizerId, UUID id, EventRequest request) {
        Event event = loadOwned(organizerId, id);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ConflictException("Cancelled events cannot be edited");
        }
        if (event.getStatus() == EventStatus.PUBLISHED && request.capacity() != event.getCapacity()) {
            throw new ConflictException("Capacity cannot be changed once an event is published");
        }
        apply(event, request);
        return toResponse(events.saveAndFlush(event));
    }

    @Transactional
    public EventResponse publish(UUID organizerId, UUID id) {
        Event event = loadOwned(organizerId, id);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ConflictException("Only draft events can be published");
        }
        if (!event.getStartsAt().isAfter(clock.instant())) {
            throw new BadRequestException("Start time must be in the future to publish");
        }
        event.setStatus(EventStatus.PUBLISHED);
        Event published = events.saveAndFlush(event);
        inventory.open(published.getId(), published.getCapacity());
        return toResponse(published);
    }

    private EventResponse toResponse(Event event) {
        return EventResponse.from(event, availability(List.of(event)).get(event.getId()));
    }

    private Map<UUID, Integer> availability(List<Event> source) {
        return inventory.availableTickets(source.stream().map(Event::getId).toList());
    }

    private Event loadOwned(UUID organizerId, UUID id) {
        Event event = events.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new ForbiddenOperationException("You can only manage your own events");
        }
        return event;
    }

    private static void apply(Event event, EventRequest request) {
        event.setTitle(request.title().trim());
        event.setDescription(blankToNull(request.description()));
        event.setCategory(request.category());
        event.setLocation(request.location().trim());
        event.setStartsAt(request.startsAt());
        event.setPosterUrl(blankToNull(request.posterUrl()));
        event.setPriceCents(request.priceCents());
        event.setCapacity(request.capacity());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static LocalDate plusOneDay(LocalDate date) {
        return date == null ? null : date.plusDays(1);
    }

    private static Instant startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
