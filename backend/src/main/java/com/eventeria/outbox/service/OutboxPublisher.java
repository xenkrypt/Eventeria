package com.eventeria.outbox.service;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.eventeria.common.kafka.KafkaContract;
import com.eventeria.outbox.config.OutboxProperties;
import com.eventeria.outbox.entity.OutboxEvent;
import com.eventeria.outbox.repository.OutboxEventRepository;
import java.time.Clock;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final OutboxProperties properties;
    private final Clock clock;

    /**
     * Rows stay locked for the whole batch. The batch stops at the first failure and leaves that row PENDING, so
     * order is kept and nothing is lost. A send that timed out may still reach the broker and be sent again on the
     * next run; consumers deduplicate on the message id.
     */
    @Transactional
    public int publishPending() {
        int published = 0;
        for (OutboxEvent event : outbox.lockPending(properties.batchSize())) {
            if (!send(event)) {
                break;
            }
            event.markPublished(clock.instant());
            published++;
        }
        return published;
    }

    private boolean send(OutboxEvent event) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                KafkaContract.BOOKING_EVENTS, event.getAggregateId().toString(), event.getPayload().toString());
        record.headers().add(KafkaContract.MESSAGE_ID_HEADER, event.getId().toString().getBytes(UTF_8));
        record.headers().add(KafkaContract.EVENT_TYPE_HEADER, event.getEventType().getBytes(UTF_8));
        try {
            kafka.send(record).get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | RuntimeException ex) {
            log.warn("Outbox message {} was not published, it stays pending and will be retried", event.getId(), ex);
            return false;
        }
    }
}
