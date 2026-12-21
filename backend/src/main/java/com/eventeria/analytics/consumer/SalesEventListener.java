package com.eventeria.analytics.consumer;

import com.eventeria.analytics.service.SalesStatsUpdater;
import com.eventeria.bookings.event.BookingEventParser;
import com.eventeria.common.kafka.KafkaContract;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SalesEventListener {

    public static final String LISTENER_ID = "analytics-listener";

    private final SalesStatsUpdater updater;
    private final BookingEventParser parser;

    /** Its own consumer group, so it sees every message regardless of what the notification consumer does. */
    @KafkaListener(id = LISTENER_ID, topics = KafkaContract.BOOKING_EVENTS, groupId = SalesStatsUpdater.CONSUMER_NAME)
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        updater.apply(parser.parse(record));
        acknowledgment.acknowledge();
    }
}
