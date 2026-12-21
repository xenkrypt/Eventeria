package com.eventeria.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.eventeria.analytics.service.SalesStatsUpdater;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.notifications.service.BookingEventNotifier;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;

class AnalyticsConsumerIntegrationTest extends AnalyticsTestSupport {

    @Test
    void aConfirmedBookingRaisesTheStatisticsAndACancellationReversesThem() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);

        UUID bookingId = book(buyer, eventId, 3);
        awaitAnalytics(1);
        assertThat(statsOf(eventId)).isEqualTo(new Stats(3, 4500, 1, 0));

        cancel(buyer, bookingId);
        awaitAnalytics(2);
        assertThat(statsOf(eventId)).isEqualTo(new Stats(0, 0, 1, 1));
    }

    @Test
    void deliveringTheSameMessageTwiceCountsItOnce() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        book(buyer, eventId, 1);
        awaitAnalytics(1);

        BookingEventPayload payload = payloadAt(buyer, eventId, 2, 3000, Instant.now());
        UUID messageId = UUID.randomUUID();
        sendMessage(messageId, payload);
        sendMessage(messageId, payload);
        sendMessage(UUID.randomUUID(), payloadAt(buyer, eventId, 1, 1500, Instant.now()));

        awaitAnalytics(3);
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10))
                .until(() -> processedBy(SalesStatsUpdater.CONSUMER_NAME) == 3);
        assertThat(statsOf(eventId)).isEqualTo(new Stats(4, 6000, 3, 0));
    }

    @Test
    void manyBookingsForOneEventAtOnceGiveExactTotals() throws Exception {
        UUID eventId = publishedEvent(100);
        List<TestUser> buyers = insertAttendees(30);
        List<Callable<UUID>> bookings = new ArrayList<>();
        for (TestUser buyer : buyers) {
            bookings.add(() -> book(buyer, eventId, 2));
        }
        runConcurrently(bookings);

        awaitAnalytics(30);
        assertThat(statsOf(eventId)).isEqualTo(new Stats(60, 90_000, 30, 0));
        assertThat(statsOf(eventId)).isEqualTo(statsFromBookings(eventId));
    }

    @Test
    void bothConsumerGroupsReceiveEveryMessage() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID bookingId = book(buyer, eventId, 1);
        cancel(buyer, bookingId);
        book(buyer, eventId, 2);

        awaitAnalytics(3);
        awaitNotificationsProcessed(3);
        assertThat(outboxTotal()).isEqualTo(3);
        assertThat(notificationCount(buyer.id())).isEqualTo(3);
    }

    @Test
    void aMessageThatFailsInTheNotificationConsumerStillCountsInAnalytics() throws Exception {
        UUID eventId = publishedEvent(10);
        TestUser unknownUser = anonymous();
        BookingEventPayload payload = payloadAt(unknownUser, eventId, 2, 3000, Instant.now());
        UUID messageId = UUID.randomUUID();

        try (TopicReader dead = readerFromStart(KafkaContract.BOOKING_EVENTS_DLT)) {
            sendMessage(messageId, payload);

            awaitAnalytics(1);
            await().atMost(SLOW).until(() -> dead.poll().stream().anyMatch(r -> r.value().contains(payload.bookingId().toString())));
        }
        assertThat(statsOf(eventId)).isEqualTo(new Stats(2, 3000, 1, 0));
        assertThat(processed(BookingEventNotifier.CONSUMER_NAME, messageId)).isFalse();
    }

    @Test
    void aMessageThatFailsInAnalyticsStillCreatesTheNotification() throws Exception {
        TestUser buyer = attendee();
        UUID bookingId = bookedWithNotification(buyer, publishedEvent(10));
        awaitAnalytics(1);
        BookingEventPayload unknownEvent = payloadFor(buyer, bookingId, UUID.randomUUID());
        UUID messageId = UUID.randomUUID();

        try (TopicReader dead = readerFromStart(KafkaContract.BOOKING_EVENTS_DLT)) {
            sendMessage(messageId, unknownEvent);

            awaitNotifications(buyer.id(), 2);
            await().atMost(SLOW).until(() -> dead.poll().stream().anyMatch(r -> r.value().contains(unknownEvent.eventId().toString())));
        }
        assertThat(processed(SalesStatsUpdater.CONSUMER_NAME, messageId)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event_stats", Long.class)).isEqualTo(1);
    }

    @Test
    void statisticsMatchTheBookingsTableAfterARandomMixOfBookingsAndCancellations() throws Exception {
        UUID eventId = publishedEvent(100);
        List<TestUser> buyers = insertAttendees(15);
        Random random = new Random(42);
        List<UUID> bookingIds = new ArrayList<>();
        for (TestUser buyer : buyers) {
            bookingIds.add(book(buyer, eventId, 1 + random.nextInt(3)));
        }
        for (int i = 0; i < bookingIds.size(); i++) {
            if (random.nextBoolean()) {
                cancel(buyers.get(i), bookingIds.get(i));
            }
        }

        awaitAnalytics(outboxTotal());
        awaitOutboxPublished();
        assertThat(statsOf(eventId)).isEqualTo(statsFromBookings(eventId));
        assertThat(statsOf(eventId).cancellations()).isPositive();
    }

    @Test
    void aBookingNearMidnightCountsOnTheDayOfTheConfiguredTimeZone() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        // 18:29:59Z is 23:59:59 in India (still the 10th); one second later it is already the 11th there.
        Instant justBefore = Instant.parse("2026-03-10T18:29:59Z");
        Instant justAfter = Instant.parse("2026-03-10T18:30:00Z");
        sendMessage(UUID.randomUUID(), payloadAt(buyer, eventId, 1, 1500, justBefore));
        sendMessage(UUID.randomUUID(), payloadAt(buyer, eventId, 2, 3000, justAfter));

        awaitAnalytics(2);
        assertThat(salesOn(eventId, LocalDate.parse("2026-03-10"))).containsExactly(1L, 1500L);
        assertThat(salesOn(eventId, LocalDate.parse("2026-03-11"))).containsExactly(2L, 3000L);
    }

    private List<Long> salesOn(UUID eventId, LocalDate date) {
        return jdbc.query(
                "SELECT tickets, gross_cents FROM daily_sales WHERE event_id = ? AND sale_date = ?",
                (rs, rowNum) -> List.of(rs.getLong("tickets"), rs.getLong("gross_cents")),
                eventId, date).stream().findFirst().orElse(List.of());
    }
}
