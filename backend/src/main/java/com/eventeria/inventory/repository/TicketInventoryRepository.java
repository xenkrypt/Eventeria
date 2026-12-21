package com.eventeria.inventory.repository;

import com.eventeria.inventory.entity.TicketInventory;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketInventoryRepository extends JpaRepository<TicketInventory, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from TicketInventory i where i.eventId = :eventId")
    Optional<TicketInventory> findForUpdate(@Param("eventId") UUID eventId);

    @Query("""
            select i.eventId as eventId, i.capacity - i.held - i.confirmed as available
            from TicketInventory i
            where i.eventId in :eventIds
            """)
    List<Availability> findAvailability(@Param("eventIds") Collection<UUID> eventIds);

    interface Availability {

        UUID getEventId();

        int getAvailable();
    }
}
