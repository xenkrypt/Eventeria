package com.eventeria.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.awaitility.Awaitility.await;

import com.eventeria.auth.entity.Role;
import com.eventeria.bookings.BookingTestSupport;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.bookings.event.BookingEventType;
import com.eventeria.common.kafka.KafkaContract;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

public abstract class MessagingTestSupport extends BookingTestSupport {

    protected static final Duration SLOW = Duration.ofSeconds(60);

    @Autowired
    protected KafkaTemplate<String, String> kafka;

    protected long notificationCount(UUID userId) {
        return jdbc.queryForObject("SELECT count(*) FROM notifications WHERE user_id = ?", Long.class, userId);
    }

    protected long outboxCount(String status) {
        return jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE status = ?", Long.class, status);
    }

    protected void awaitNotifications(UUID userId, long expected) {
        await().atMost(SLOW).until(() -> notificationCount(userId) == expected);
    }

    protected void awaitOutboxPublished() {
        await().atMost(SLOW).until(() -> outboxCount("PENDING") == 0);
    }

    protected BookingEventPayload payloadFor(TestUser user, UUID bookingId, UUID eventId) {
        return new BookingEventPayload(
                bookingId, "EVT-TEST0001", user.id(), UUID.randomUUID(), eventId, "Test Event", 1, 1500, Instant.now());
    }

    protected void sendMessage(UUID messageId, String key, String value) throws Exception {
        ProducerRecord<String, String> record = new ProducerRecord<>(KafkaContract.BOOKING_EVENTS, key, value);
        record.headers().add(KafkaContract.MESSAGE_ID_HEADER, messageId.toString().getBytes(UTF_8));
        record.headers().add(KafkaContract.EVENT_TYPE_HEADER, BookingEventType.BOOKING_CONFIRMED.value().getBytes(UTF_8));
        kafka.send(record).get();
    }

    protected void sendMessage(UUID messageId, BookingEventPayload payload) throws Exception {
        sendMessage(messageId, payload.eventId().toString(), json.writeValueAsString(payload));
    }

    protected UUID bookedWithNotification(TestUser user, UUID eventId) throws Exception {
        UUID bookingId = book(user, eventId, 1);
        awaitNotifications(user.id(), 1);
        return bookingId;
    }

    protected void pauseKafka() {
        KAFKA.getDockerClient().pauseContainerCmd(KAFKA.getContainerId()).exec();
    }

    protected void resumeKafka() {
        KAFKA.getDockerClient().unpauseContainerCmd(KAFKA.getContainerId()).exec();
    }

    protected TestUser attendee() throws Exception {
        return register(Role.ATTENDEE);
    }

    protected TopicReader readerFromEnd(String topic) {
        return new TopicReader(topic, false);
    }

    protected TopicReader readerFromStart(String topic) {
        return new TopicReader(topic, true);
    }

    protected static final class TopicReader implements AutoCloseable {

        private final KafkaConsumer<String, String> consumer;
        private final List<ConsumerRecord<String, String>> records = new ArrayList<>();

        private TopicReader(String topic, boolean fromStart) {
            Properties props = new Properties();
            props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
            props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            consumer = new KafkaConsumer<>(props);
            List<TopicPartition> partitions = consumer.partitionsFor(topic).stream()
                    .map(info -> new TopicPartition(topic, info.partition()))
                    .toList();
            consumer.assign(partitions);
            if (fromStart) {
                consumer.seekToBeginning(partitions);
            } else {
                consumer.seekToEnd(partitions);
                partitions.forEach(consumer::position);
            }
        }

        public List<ConsumerRecord<String, String>> poll() {
            consumer.poll(Duration.ofMillis(300)).forEach(records::add);
            return records;
        }

        @Override
        public void close() {
            consumer.close();
        }
    }
}
