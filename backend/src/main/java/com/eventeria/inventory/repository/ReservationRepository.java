package com.eventeria.inventory.repository;

import com.eventeria.inventory.entity.Reservation;
import com.eventeria.inventory.entity.ReservationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    Optional<Reservation> findByIdAndUserId(UUID id, UUID userId);

    Optional<Reservation> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    List<Reservation> findByEventIdAndStatusAndExpiresAtLessThanEqual(
            UUID eventId, ReservationStatus status, Instant cutoff);

    @Query("select r.event.id from Reservation r where r.id = :id and r.user.id = :userId")
    Optional<UUID> findEventIdByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("""
            select distinct r.event.id from Reservation r
            where r.status = :status and r.expiresAt <= :cutoff
            order by r.event.id
            """)
    List<UUID> findEventIdsWithHoldsExpiredBy(
            @Param("status") ReservationStatus status, @Param("cutoff") Instant cutoff);

    @Query(value = "select pg_advisory_xact_lock(hashtextextended(:key, 0))::text", nativeQuery = true)
    String lockIdempotencyKey(@Param("key") String key);
}
