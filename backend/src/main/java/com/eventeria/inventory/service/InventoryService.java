package com.eventeria.inventory.service;

import com.eventeria.inventory.entity.TicketInventory;
import com.eventeria.inventory.repository.TicketInventoryRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final TicketInventoryRepository inventories;

    @Transactional
    public void open(UUID eventId, int capacity) {
        inventories.save(TicketInventory.open(eventId, capacity));
    }

    @Transactional(readOnly = true)
    public Map<UUID, Integer> availableTickets(Collection<UUID> eventIds) {
        Map<UUID, Integer> available = new HashMap<>();
        if (!eventIds.isEmpty()) {
            inventories.findAvailability(eventIds)
                    .forEach(row -> available.put(row.getEventId(), row.getAvailable()));
        }
        return available;
    }
}
