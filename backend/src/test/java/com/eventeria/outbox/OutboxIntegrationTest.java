package com.eventeria.outbox;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.messaging.MessagingTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

class OutboxIntegrationTest extends MessagingTestSupport {

    @Test
    void confirmAndCancelEachWriteAnOutboxRowWithTheBookingChange() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);

        UUID bookingId = book(buyer, eventId, 2);
        cancel(buyer, bookingId);

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT event_type, aggregate_id, payload::text AS payload FROM outbox_events ORDER BY created_at");
        assertThat(rows).extracting(row -> row.get("event_type")).containsExactly("BookingConfirmed", "BookingCancelled");
        assertThat(rows).allSatisfy(row -> assertThat(row.get("aggregate_id")).isEqualTo(eventId));

        JsonNode payload = json.readTree((String) rows.get(0).get("payload"));
        assertThat(payload.get("bookingId").asText()).isEqualTo(bookingId.toString());
        assertThat(payload.get("userId").asText()).isEqualTo(buyer.id().toString());
        assertThat(payload.get("eventId").asText()).isEqualTo(eventId.toString());
        assertThat(payload.get("quantity").asInt()).isEqualTo(2);
        assertThat(payload.get("totalCents").asLong()).isEqualTo(3000);
        assertThat(payload.get("bookingReference").asText()).startsWith("EVT-");
        assertThat(payload.get("eventTitle").asText()).startsWith("Concert");
        assertThat(payload.hasNonNull("organizerId")).isTrue();
        assertThat(payload.hasNonNull("occurredAt")).isTrue();
    }

    @Test
    void aFailureAfterTheOutboxWriteLeavesNeitherTheBookingNorTheMessage() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(buyer, eventId, 2, "atomic"));

        jdbc.execute("""
                CREATE FUNCTION fail_inventory_update() RETURNS trigger AS $$
                BEGIN RAISE EXCEPTION 'simulated failure'; END; $$ LANGUAGE plpgsql
                """);
        jdbc.execute("""
                CREATE TRIGGER fail_inventory_update BEFORE UPDATE ON ticket_inventory
                FOR EACH ROW EXECUTE FUNCTION fail_inventory_update()
                """);
        try {
            assertThat(statusOf(confirm(buyer, reservationId))).isEqualTo(500);
        } finally {
            jdbc.execute("DROP TRIGGER fail_inventory_update ON ticket_inventory");
            jdbc.execute("DROP FUNCTION fail_inventory_update()");
        }

        assertThat(countBookings(eventId)).isZero();
        assertThat(outboxCount("PENDING") + outboxCount("PUBLISHED")).isZero();
        assertThat(held(eventId)).isEqualTo(2);
        assertThat(confirmed(eventId)).isZero();
    }

    @Test
    void thePublisherSendsToTheTopicKeyedByEventThenMarksTheRowPublished() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);

        try (TopicReader reader = readerFromEnd(KafkaContract.BOOKING_EVENTS)) {
            UUID bookingId = book(buyer, eventId, 1);

            await().atMost(SLOW).until(() -> reader.poll().stream().anyMatch(r -> r.value().contains(bookingId.toString())));
            ConsumerRecord<String, String> record = reader.poll().stream()
                    .filter(r -> r.value().contains(bookingId.toString()))
                    .findFirst()
                    .orElseThrow();

            assertThat(record.key()).isEqualTo(eventId.toString());
            assertThat(new String(record.headers().lastHeader(KafkaContract.EVENT_TYPE_HEADER).value(), UTF_8))
                    .isEqualTo("BookingConfirmed");
            String messageId = new String(record.headers().lastHeader(KafkaContract.MESSAGE_ID_HEADER).value(), UTF_8);
            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                            "SELECT status FROM outbox_events WHERE id = ?::uuid", String.class, messageId))
                    .isEqualTo("PUBLISHED"));
            assertThat(jdbc.queryForObject(
                            "SELECT published_at IS NOT NULL FROM outbox_events WHERE id = ?::uuid", Boolean.class, messageId))
                    .isTrue();
        }
    }

    @Test
    void bookingStillSucceedsWhileKafkaIsUnreachableAndTheMessageIsDeliveredOnceItReturns() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);

        pauseKafka();
        try {
            UUID bookingId = book(buyer, eventId, 1);

            fetchBooking(buyer, bookingId).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
            await().during(Duration.ofSeconds(4)).atMost(Duration.ofSeconds(10)).until(() -> outboxCount("PENDING") == 1);
            assertThat(outboxCount("PUBLISHED")).isZero();
            assertThat(notificationCount(buyer.id())).isZero();
        } finally {
            resumeKafka();
        }

        awaitOutboxPublished();
        awaitNotifications(buyer.id(), 1);
        await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(10)).until(() -> notificationCount(buyer.id()) == 1);
    }
}
