package com.eventeria.outbox.service;

import com.eventeria.outbox.entity.OutboxEvent;
import com.eventeria.outbox.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository outbox;
    private final ObjectMapper mapper;
    private final Clock clock;

    /**
     * Mandatory so a message can only be recorded together with the change it describes: both commit or neither.
     * {@code created_at} comes from the application clock rather than the database default, because the caller
     * already holds the inventory lock; events of one ticketed event are therefore stamped in lock order.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String eventType, UUID aggregateId, Object payload) {
        outbox.save(OutboxEvent.pending(eventType, aggregateId, mapper.valueToTree(payload), clock.instant()));
    }
}
