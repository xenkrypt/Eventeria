package com.eventeria.notifications.consumer;

import com.eventeria.bookings.event.BookingEventParser;
import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.notifications.service.BookingEventNotifier;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookingEventListener {

    public static final String LISTENER_ID = "notification-listener";

    private final BookingEventNotifier notifier;
    private final BookingEventParser parser;

    /** The offset is committed only after the notifier's database transaction has succeeded. */
    @KafkaListener(id = LISTENER_ID, topics = KafkaContract.BOOKING_EVENTS, groupId = BookingEventNotifier.CONSUMER_NAME)
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        notifier.notify(parser.parse(record));
        acknowledgment.acknowledge();
    }
}
