package com.eventeria.analytics;

import static org.awaitility.Awaitility.await;

import com.eventeria.analytics.service.SalesStatsUpdater;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.messaging.MessagingTestSupport;
import com.eventeria.notifications.service.BookingEventNotifier;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

abstract class AnalyticsTestSupport extends MessagingTestSupport {

    /** Matches app.analytics.time-zone in IntegrationTest, deliberately not UTC so day boundaries are exercised. */
    static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    record Stats(long ticketsSold, long grossCents, int confirmations, int cancellations) {}

    protected Stats statsOf(UUID eventId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT tickets_sold, gross_cents, confirmations, cancellations FROM event_stats WHERE event_id = ?", eventId);
        if (rows.isEmpty()) {
            return new Stats(0, 0, 0, 0);
        }
        Map<String, Object> row = rows.get(0);
        return new Stats(
                ((Number) row.get("tickets_sold")).longValue(),
                ((Number) row.get("gross_cents")).longValue(),
                ((Number) row.get("confirmations")).intValue(),
                ((Number) row.get("cancellations")).intValue());
    }

    /** What the statistics should be, computed straight from the bookings table. */
    protected Stats statsFromBookings(UUID eventId) {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COALESCE(sum(quantity) FILTER (WHERE status = 'CONFIRMED'), 0) AS tickets,
                       COALESCE(sum(total_cents) FILTER (WHERE status = 'CONFIRMED'), 0) AS gross,
                       count(*) AS confirmations,
                       count(*) FILTER (WHERE status = 'CANCELLED') AS cancellations
                FROM bookings WHERE event_id = ?
                """, eventId);
        return new Stats(
                ((Number) row.get("tickets")).longValue(),
                ((Number) row.get("gross")).longValue(),
                ((Number) row.get("confirmations")).intValue(),
                ((Number) row.get("cancellations")).intValue());
    }

    protected long processedBy(String consumer) {
        return jdbc.queryForObject("SELECT count(*) FROM processed_events WHERE consumer_name = ?", Long.class, consumer);
    }

    protected boolean processed(String consumer, UUID messageId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM processed_events WHERE consumer_name = ? AND event_id = ?", Long.class, consumer, messageId) > 0;
    }

    protected void awaitAnalytics(long messages) {
        await().atMost(SLOW).until(() -> processedBy(SalesStatsUpdater.CONSUMER_NAME) == messages);
    }

    protected void awaitNotificationsProcessed(long messages) {
        await().atMost(SLOW).until(() -> processedBy(BookingEventNotifier.CONSUMER_NAME) == messages);
    }

    protected long outboxTotal() {
        return jdbc.queryForObject("SELECT count(*) FROM outbox_events", Long.class);
    }

    protected BookingEventPayload payloadAt(TestUser user, UUID eventId, int quantity, long totalCents, java.time.Instant at) {
        return new BookingEventPayload(
                UUID.randomUUID(), "EVT-TEST" + quantity, user.id(), UUID.randomUUID(), eventId, "Test Event", quantity, totalCents, at);
    }
}
