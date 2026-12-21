package com.eventeria.analytics.service;

import com.eventeria.analytics.config.AnalyticsProperties;
import com.eventeria.analytics.dto.DailySalesResponse;
import com.eventeria.analytics.dto.DashboardEventResponse;
import com.eventeria.analytics.dto.DashboardSummaryResponse;
import com.eventeria.analytics.dto.EventStatsResponse;
import com.eventeria.analytics.dto.OrganizerBookingResponse;
import com.eventeria.analytics.repository.SalesStatsRepository;
import com.eventeria.analytics.repository.SalesStatsRepository.DailySalesRow;
import com.eventeria.analytics.repository.SalesStatsRepository.EventStatsRow;
import com.eventeria.bookings.repository.BookingRepository;
import com.eventeria.common.dto.PageResponse;
import com.eventeria.events.dto.EventResponse;
import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventStatus;
import com.eventeria.events.service.EventService;
import com.eventeria.inventory.service.InventoryService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrganizerAnalyticsService {

    private static final int DEFAULT_DAYS = 30;
    private static final int MAX_DAYS = 90;
    private static final int MAX_PAGE_SIZE = 50;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final EventService events;
    private final SalesStatsRepository stats;
    private final BookingRepository bookings;
    private final InventoryService inventory;
    private final AnalyticsProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary(UUID organizerId) {
        List<EventResponse> own = events.listOwn(organizerId);
        Map<UUID, EventStatsRow> statsByEvent = stats.findEventStats(own.stream().map(EventResponse::id).toList()).stream()
                .collect(Collectors.toMap(EventStatsRow::eventId, Function.identity()));

        List<DashboardEventResponse> rows = own.stream().map(event -> {
            EventStatsRow row = statsByEvent.get(event.id());
            return new DashboardEventResponse(
                    event.id(),
                    event.title(),
                    event.status(),
                    event.startsAt(),
                    event.capacity(),
                    row == null ? 0 : row.ticketsSold(),
                    row == null ? 0 : row.grossCents(),
                    remaining(event.availableTickets()));
        }).toList();

        return new DashboardSummaryResponse(
                (int) own.stream().filter(event -> event.status() == EventStatus.PUBLISHED).count(),
                rows.stream().mapToLong(DashboardEventResponse::ticketsSold).sum(),
                rows.stream().mapToLong(DashboardEventResponse::grossCents).sum(),
                statsByEvent.values().stream().mapToLong(EventStatsRow::cancellations).sum(),
                rows.stream().mapToLong(DashboardEventResponse::remainingTickets).sum(),
                rows);
    }

    @Transactional(readOnly = true)
    public EventStatsResponse eventStats(UUID organizerId, UUID eventId, Integer days) {
        Event event = events.loadOwned(organizerId, eventId);
        EventStatsRow row = stats.findEventStats(List.of(eventId)).stream().findFirst().orElse(null);
        long ticketsSold = row == null ? 0 : row.ticketsSold();
        int remaining = remaining(inventory.availableTickets(List.of(eventId)).get(eventId));
        return new EventStatsResponse(
                eventId,
                event.getTitle(),
                event.getStatus(),
                event.getCapacity(),
                ticketsSold,
                row == null ? 0 : row.grossCents(),
                row == null ? 0 : row.confirmations(),
                row == null ? 0 : row.cancellations(),
                remaining,
                soldPercent(ticketsSold, event.getCapacity()),
                row == null ? null : row.updatedAt(),
                dailySales(eventId, days));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrganizerBookingResponse> bookings(UUID organizerId, UUID eventId, int page, int size) {
        events.loadOwned(organizerId, eventId);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), NEWEST_FIRST);
        return PageResponse.from(bookings.findByEventId(eventId, pageable).map(OrganizerBookingResponse::from));
    }

    /** One entry per day, so the chart has no gaps. */
    private List<DailySalesResponse> dailySales(UUID eventId, Integer requestedDays) {
        int days = requestedDays == null ? DEFAULT_DAYS : Math.min(Math.max(requestedDays, 1), MAX_DAYS);
        LocalDate today = clock.instant().atZone(properties.timeZone()).toLocalDate();
        LocalDate first = today.minusDays(days - 1L);
        Map<LocalDate, DailySalesRow> sales = stats.findDailySales(eventId, first, today).stream()
                .collect(Collectors.toMap(DailySalesRow::saleDate, Function.identity()));
        return IntStream.range(0, days)
                .mapToObj(first::plusDays)
                .map(date -> {
                    DailySalesRow row = sales.get(date);
                    return new DailySalesResponse(date, row == null ? 0 : row.tickets(), row == null ? 0 : row.grossCents());
                })
                .toList();
    }

    /** An event without inventory is not on sale yet, so nothing is available. */
    private static int remaining(Integer available) {
        return available == null ? 0 : available;
    }

    private static double soldPercent(long ticketsSold, int capacity) {
        return capacity == 0 ? 0 : Math.round(ticketsSold * 1000.0 / capacity) / 10.0;
    }
}
