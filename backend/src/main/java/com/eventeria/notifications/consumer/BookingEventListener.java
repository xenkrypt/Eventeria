package com.eventeria.notifications.consumer;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.bookings.event.BookingEventType;
import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.common.kafka.MalformedMessageException;
import com.eventeria.notifications.service.BookingEventNotifier;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookingEventListener {

    public static final String LISTENER_ID = "notification-listener";

    private final BookingEventNotifier notifier;
    private final ObjectMapper mapper;

    /** The offset is committed only after the notifier's database transaction has succeeded. */
    @KafkaListener(id = LISTENER_ID, topics = KafkaContract.BOOKING_EVENTS, groupId = BookingEventNotifier.CONSUMER_NAME)
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        UUID messageId = messageId(record);
        BookingEventType type = BookingEventType.fromValue(header(record, KafkaContract.EVENT_TYPE_HEADER))
                .orElseThrow(() -> new MalformedMessageException("Unknown event type"));
        notifier.notify(messageId, type, payload(record));
        acknowledgment.acknowledge();
    }

    private UUID messageId(ConsumerRecord<String, String> record) {
        try {
            return UUID.fromString(header(record, KafkaContract.MESSAGE_ID_HEADER));
        } catch (IllegalArgumentException ex) {
            throw new MalformedMessageException("Missing or invalid message id", ex);
        }
    }

    private BookingEventPayload payload(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            throw new MalformedMessageException("Empty message");
        }
        try {
            BookingEventPayload payload = mapper.readValue(record.value(), BookingEventPayload.class);
            if (payload.bookingId() == null || payload.userId() == null || payload.eventTitle() == null
                    || payload.bookingReference() == null) {
                throw new MalformedMessageException("Message is missing required fields");
            }
            return payload;
        } catch (JsonProcessingException ex) {
            throw new MalformedMessageException("Message is not valid JSON", ex);
        }
    }

    private static String header(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), UTF_8);
    }
}
