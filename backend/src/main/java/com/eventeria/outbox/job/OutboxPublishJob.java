package com.eventeria.outbox.job;

import com.eventeria.outbox.config.OutboxProperties;
import com.eventeria.outbox.service.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublishJob implements SchedulingConfigurer {

    private final OutboxPublisher publisher;
    private final OutboxProperties properties;

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(this::publishPending, properties.pollInterval());
    }

    public void publishPending() {
        try {
            int published = publisher.publishPending();
            if (published > 0) {
                log.info("Published {} outbox messages", published);
            }
        } catch (RuntimeException ex) {
            log.warn("Outbox publishing run failed, will retry", ex);
        }
    }
}
