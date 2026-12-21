package com.eventeria.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.messaging.MessagingTestSupport;
import com.eventeria.notifications.consumer.BookingEventListener;
import com.eventeria.notifications.service.BookingEventNotifier;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;

class NotificationConsumerIntegrationTest extends MessagingTestSupport {

    @Autowired
    private KafkaListenerEndpointRegistry listeners;

    @Test
    void confirmingAndCancellingABookingEachCreateOneNotification() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);

        UUID bookingId = book(buyer, eventId, 2);
        awaitNotifications(buyer.id(), 1);
        cancel(buyer, bookingId);
        awaitNotifications(buyer.id(), 2);

        var rows = jdbc.queryForList(
                "SELECT type, message, read, booking_id FROM notifications WHERE user_id = ? ORDER BY created_at", buyer.id());
        assertThat(rows.get(0).get("type")).isEqualTo("BOOKING_CONFIRMED");
        assertThat((String) rows.get(0).get("message")).contains("Concert").contains("2 tickets").contains("EVT-");
        assertThat(rows.get(1).get("type")).isEqualTo("BOOKING_CANCELLED");
        assertThat((String) rows.get(1).get("message")).contains("Concert").contains("EVT-");
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.get("read")).isEqualTo(false);
            assertThat(row.get("booking_id")).isEqualTo(bookingId);
        });
    }

    @Test
    void deliveringTheSameMessageTwiceCreatesExactlyOneNotification() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID bookingId = bookedWithNotification(buyer, eventId);
        resetNotifications();

        BookingEventPayload payload = payloadFor(buyer, bookingId, eventId);
        UUID messageId = UUID.randomUUID();
        sendMessage(messageId, payload);
        sendMessage(messageId, payload);
        UUID barrier = UUID.randomUUID();
        sendMessage(barrier, payload);

        awaitNotifications(buyer.id(), 2);
        await().during(java.time.Duration.ofSeconds(2)).atMost(java.time.Duration.ofSeconds(10))
                .until(() -> notificationCount(buyer.id()) == 2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM processed_events WHERE consumer_name = ? AND event_id = ?", Long.class,
                BookingEventNotifier.CONSUMER_NAME, messageId))
                .isEqualTo(1);
    }

    @Test
    void aRestartedConsumerResumesFromItsCommittedOffsetWithoutReprocessing() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID bookingId = bookedWithNotification(buyer, eventId);
        for (int i = 0; i < 3; i++) {
            sendMessage(UUID.randomUUID(), payloadFor(buyer, bookingId, eventId));
        }
        awaitNotifications(buyer.id(), 4);

        listeners.getListenerContainer(BookingEventListener.LISTENER_ID).stop();
        resetNotifications();
        for (int i = 0; i < 2; i++) {
            sendMessage(UUID.randomUUID(), payloadFor(buyer, bookingId, eventId));
        }
        listeners.getListenerContainer(BookingEventListener.LISTENER_ID).start();

        awaitNotifications(buyer.id(), 2);
        await().during(java.time.Duration.ofSeconds(3)).atMost(java.time.Duration.ofSeconds(10))
                .until(() -> notificationCount(buyer.id()) == 2);
    }

    @Test
    void aMalformedMessageGoesToTheDeadLetterTopicAndLaterMessagesAreStillProcessed() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID bookingId = bookedWithNotification(buyer, eventId);
        resetNotifications();

        try (TopicReader dead = readerFromStart(KafkaContract.BOOKING_EVENTS_DLT)) {
            sendMessage(UUID.randomUUID(), eventId.toString(), "this is not json");
            sendMessage(UUID.randomUUID(), payloadFor(buyer, bookingId, eventId));

            awaitNotifications(buyer.id(), 1);
            await().atMost(SLOW).until(() -> dead.poll().stream().anyMatch(r -> "this is not json".equals(r.value())));
        }
    }

    @Test
    void aMessageThatKeepsFailingIsRetriedThenDeadLetteredWithoutBlockingThePartition() throws Exception {
        TestUser buyer = attendee();
        UUID eventId = publishedEvent(10);
        UUID bookingId = bookedWithNotification(buyer, eventId);
        resetNotifications();

        BookingEventPayload unknownUser = new BookingEventPayload(
                bookingId, "EVT-TEST0002", UUID.randomUUID(), UUID.randomUUID(), eventId, "Ghost", 1, 0, java.time.Instant.now());
        try (TopicReader dead = readerFromStart(KafkaContract.BOOKING_EVENTS_DLT)) {
            sendMessage(UUID.randomUUID(), unknownUser);
            sendMessage(UUID.randomUUID(), payloadFor(buyer, bookingId, eventId));

            awaitNotifications(buyer.id(), 1);
            await().atMost(SLOW).until(() -> dead.poll().stream().anyMatch(r -> r.value().contains("EVT-TEST0002")));
        }
    }

    private void resetNotifications() {
        jdbc.update("DELETE FROM notifications");
    }
}
