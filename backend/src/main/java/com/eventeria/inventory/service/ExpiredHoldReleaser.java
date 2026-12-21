package com.eventeria.inventory.service;

import com.eventeria.inventory.entity.Reservation;
import com.eventeria.inventory.entity.ReservationStatus;
import com.eventeria.inventory.entity.TicketInventory;
import com.eventeria.inventory.repository.ReservationRepository;
import com.eventeria.inventory.repository.TicketInventoryRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change to {@code held} takes the inventory row lock first and only then touches reservations,
 * so a hold can only leave the HELD state once.
 */
@Component
@RequiredArgsConstructor
public class ExpiredHoldReleaser {

    private final ReservationRepository reservations;
    private final TicketInventoryRepository inventories;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public int releaseExpired(TicketInventory lockedInventory) {
        List<Reservation> expired = reservations.findByEventIdAndStatusAndExpiresAtLessThanEqual(
                lockedInventory.getEventId(), ReservationStatus.HELD, clock.instant());
        int tickets = 0;
        for (Reservation reservation : expired) {
            reservation.expire();
            tickets += reservation.getQuantity();
        }
        if (tickets > 0) {
            lockedInventory.release(tickets);
        }
        return expired.size();
    }

    @Transactional
    public int expireForEvent(UUID eventId) {
        return inventories.findForUpdate(eventId).map(this::releaseExpired).orElse(0);
    }

    @Transactional(readOnly = true)
    public List<UUID> eventsWithExpiredHolds() {
        return reservations.findEventIdsWithHoldsExpiredBy(ReservationStatus.HELD, clock.instant());
    }
}
