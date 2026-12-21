package com.eventeria.common.kafka;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;

@Configuration
public class KafkaConfig {

    private static final long MAX_RETRY_INTERVAL_MS = 10_000;

    @Bean
    NewTopic bookingEventsTopic(KafkaAppProperties properties) {
        return TopicBuilder.name(KafkaContract.BOOKING_EVENTS).partitions(properties.partitions()).replicas(1).build();
    }

    // The recoverer publishes to the same partition number, so the dead-letter topic needs as many partitions.
    @Bean
    NewTopic bookingEventsDeadLetterTopic(KafkaAppProperties properties) {
        return TopicBuilder.name(KafkaContract.BOOKING_EVENTS_DLT)
                .partitions(properties.partitions())
                .replicas(1)
                .build();
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template, KafkaAppProperties properties) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(properties.maxRetries());
        backOff.setInitialInterval(properties.retryInterval().toMillis());
        backOff.setMultiplier(2);
        backOff.setMaxInterval(MAX_RETRY_INTERVAL_MS);

        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(
                        template,
                        (record, exception) -> new TopicPartition(KafkaContract.BOOKING_EVENTS_DLT, record.partition())),
                backOff);
        // Offsets are committed manually, so a record sent to the dead-letter topic must be committed here.
        handler.setCommitRecovered(true);
        handler.addNotRetryableExceptions(MalformedMessageException.class);
        return handler;
    }
}
