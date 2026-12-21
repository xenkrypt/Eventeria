package com.eventeria.bookings.event;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.common.kafka.MalformedMessageException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.stereotype.Component;

/** Shared by every booking-events consumer, so a bad message is rejected the same way everywhere. */
@Component
@RequiredArgsConstructor
public class BookingEventParser {

    private final ObjectMapper mapper;

    public BookingEventMessage parse(ConsumerRecord<String, String> record) {
        UUID messageId = messageId(record);
        BookingEventType type = BookingEventType.fromValue(header(record, KafkaContract.EVENT_TYPE_HEADER))
                .orElseThrow(() -> new MalformedMessageException("Unknown event type"));
        return new BookingEventMessage(messageId, type, payload(record));
    }

    private UUID messageId(ConsumerRecord<String, String> record) {
        try {
            return UUID.fromString(header(record, KafkaContract.MESSAGE_ID_HEADER));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new MalformedMessageException("Missing or invalid message id", ex);
        }
    }

    private BookingEventPayload payload(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            throw new MalformedMessageException("Empty message");
        }
        try {
            BookingEventPayload payload = mapper.readValue(record.value(), BookingEventPayload.class);
            if (payload.bookingId() == null || payload.userId() == null || payload.eventId() == null
                    || payload.eventTitle() == null || payload.bookingReference() == null
                    || payload.occurredAt() == null) {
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
