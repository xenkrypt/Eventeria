package com.eventeria.bookings.repository;

import com.eventeria.bookings.entity.Booking;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @EntityGraph(attributePaths = "event")
    Optional<Booking> findByIdAndUserId(UUID id, UUID userId);

    @EntityGraph(attributePaths = "event")
    Optional<Booking> findByReservationId(UUID reservationId);

    @EntityGraph(attributePaths = "event")
    List<Booking> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId);

    @EntityGraph(attributePaths = "user")
    Page<Booking> findByEventId(UUID eventId, Pageable pageable);

    boolean existsByBookingReference(String bookingReference);

    @Query("select b.event.id from Booking b where b.id = :id and b.user.id = :userId")
    Optional<UUID> findEventIdByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
