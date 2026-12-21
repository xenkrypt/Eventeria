package com.eventeria.common.kafka;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProcessedEventRepository {

    private final JdbcClient jdbc;

    /**
     * Must run in the same transaction as the consumer's own writes. A concurrent duplicate blocks on the
     * primary key until the first transaction ends, then inserts nothing.
     *
     * @return true if this consumer had not seen the message before
     */
    public boolean markProcessed(String consumerName, UUID eventId, Instant processedAt) {
        return jdbc.sql("""
                        INSERT INTO processed_events (consumer_name, event_id, processed_at)
                        VALUES (:consumer, :eventId, :processedAt)
                        ON CONFLICT DO NOTHING
                        """)
                        .param("consumer", consumerName)
                        .param("eventId", eventId)
                        .param("processedAt", Timestamp.from(processedAt))
                        .update()
                > 0;
    }
}
