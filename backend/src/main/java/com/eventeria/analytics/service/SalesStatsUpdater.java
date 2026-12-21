package com.eventeria.analytics.service;

import com.eventeria.analytics.config.AnalyticsProperties;
import com.eventeria.analytics.repository.SalesStatsRepository;
import com.eventeria.bookings.event.BookingEventMessage;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.bookings.event.BookingEventType;
import com.eventeria.common.kafka.ProcessedEventRepository;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesStatsUpdater {

    public static final String CONSUMER_NAME = "analytics-service";

    private final ProcessedEventRepository processedEvents;
    private final SalesStatsRepository stats;
    private final AnalyticsProperties properties;
    private final Clock clock;

    /** The processed-events row and both increments commit together, so a redelivery can never count twice. */
    @Transactional
    public void apply(BookingEventMessage message) {
        if (!processedEvents.markProcessed(CONSUMER_NAME, message.messageId(), clock.instant())) {
            log.debug("Message {} was already processed, skipping", message.messageId());
            return;
        }
        BookingEventPayload payload = message.payload();
        boolean confirmed = message.type() == BookingEventType.BOOKING_CONFIRMED;
        int sign = confirmed ? 1 : -1;
        long tickets = sign * (long) payload.quantity();
        long grossCents = sign * payload.totalCents();
        LocalDate saleDate = payload.occurredAt().atZone(properties.timeZone()).toLocalDate();

        stats.addToEventStats(payload.eventId(), tickets, grossCents, confirmed ? 1 : 0, confirmed ? 0 : 1, clock.instant());
        stats.addToDailySales(payload.eventId(), saleDate, tickets, grossCents);
    }
}
