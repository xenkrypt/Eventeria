package com.eventeria.inventory.job;

import com.eventeria.inventory.config.ReservationProperties;
import com.eventeria.inventory.service.ExpiredHoldReleaser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ReservationExpiryJob implements SchedulingConfigurer {

    private final ExpiredHoldReleaser releaser;
    private final ReservationProperties properties;

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(this::expireDueHolds, properties.expiryInterval());
    }

    public void expireDueHolds() {
        for (var eventId : releaser.eventsWithExpiredHolds()) {
            try {
                int expired = releaser.expireForEvent(eventId);
                if (expired > 0) {
                    log.info("Expired {} holds for event {}", expired, eventId);
                }
            } catch (RuntimeException ex) {
                log.warn("Could not expire holds for event {}", eventId, ex);
            }
        }
    }
}
