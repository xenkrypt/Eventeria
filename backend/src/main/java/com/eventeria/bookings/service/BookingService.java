package com.eventeria.bookings.service;

import com.eventeria.bookings.config.BookingProperties;
import com.eventeria.bookings.dto.BookingResponse;
import com.eventeria.bookings.entity.Booking;
import com.eventeria.bookings.entity.BookingStatus;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.bookings.event.BookingEventType;
import com.eventeria.bookings.repository.BookingRepository;
import com.eventeria.common.exception.ConflictException;
import com.eventeria.common.exception.ResourceNotFoundException;
import com.eventeria.inventory.entity.Reservation;
import com.eventeria.inventory.entity.ReservationStatus;
import com.eventeria.inventory.entity.TicketInventory;
import com.eventeria.inventory.repository.ReservationRepository;
import com.eventeria.inventory.repository.TicketInventoryRepository;
import com.eventeria.outbox.service.OutboxService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confirm and cancel take the inventory row lock first and only then touch the reservation or booking,
 * the same order reserve, release and the expiry job use, so none of them can deadlock or double-count.
 * The matching outbox message is recorded in the same transaction; Kafka is never called from here.
 */
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final int MAX_REFERENCE_ATTEMPTS = 5;

    private final BookingRepository bookings;
    private final ReservationRepository reservations;
    private final TicketInventoryRepository inventories;
    private final BookingReferenceGenerator references;
    private final BookingProperties properties;
    private final OutboxService outbox;
    private final Clock clock;

    @Transactional
    public BookingResult confirm(UUID userId, UUID reservationId) {
        UUID eventId = reservations.findEventIdByIdAndUserId(reservationId, userId)
                .orElseThrow(BookingService::reservationNotFound);
        TicketInventory inventory = inventories.findForUpdate(eventId).orElseThrow(BookingService::reservationNotFound);
        Reservation reservation = reservations.findById(reservationId).orElseThrow(BookingService::reservationNotFound);

        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            Booking existing = bookings.findByReservationId(reservationId).orElseThrow(BookingService::bookingNotFound);
            return new BookingResult(toResponse(existing), false);
        }
        if (!reservation.isHeld()) {
            throw new ConflictException("This reservation is no longer active");
        }
        if (!reservation.getExpiresAt().isAfter(clock.instant())) {
            throw new ConflictException("Your hold has expired, so these tickets can no longer be booked");
        }

        inventory.confirm(reservation.getQuantity());
        reservation.confirm();
        Booking saved = bookings.saveAndFlush(Booking.builder()
                .reservation(reservation)
                .event(reservation.getEvent())
                .user(reservation.getUser())
                .quantity(reservation.getQuantity())
                .totalCents((long) reservation.getEvent().getPriceCents() * reservation.getQuantity())
                .bookingReference(uniqueReference())
                .status(BookingStatus.CONFIRMED)
                .build());
        record(BookingEventType.BOOKING_CONFIRMED, saved, clock.instant());
        return new BookingResult(toResponse(saved), true);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> list(UUID userId) {
        return bookings.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse get(UUID userId, UUID bookingId) {
        return bookings.findByIdAndUserId(bookingId, userId)
                .map(this::toResponse)
                .orElseThrow(BookingService::bookingNotFound);
    }

    @Transactional
    public BookingResponse cancel(UUID userId, UUID bookingId) {
        UUID eventId = bookings.findEventIdByIdAndUserId(bookingId, userId)
                .orElseThrow(BookingService::bookingNotFound);
        TicketInventory inventory = inventories.findForUpdate(eventId).orElseThrow(BookingService::bookingNotFound);
        Booking booking = bookings.findByIdAndUserId(bookingId, userId).orElseThrow(BookingService::bookingNotFound);

        if (booking.isCancelled()) {
            return toResponse(booking);
        }
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        if (!isCancellable(booking, now)) {
            throw new ConflictException("Bookings can only be cancelled more than "
                    + properties.cancellationCutoffHours() + " hours before the event starts");
        }

        inventory.releaseConfirmed(booking.getQuantity());
        booking.cancel(now);
        booking.getReservation().cancel();
        record(BookingEventType.BOOKING_CANCELLED, booking, now);
        return toResponse(booking);
    }

    private void record(BookingEventType type, Booking booking, Instant occurredAt) {
        outbox.record(type.value(), booking.getEvent().getId(), BookingEventPayload.from(booking, occurredAt));
    }

    private String uniqueReference() {
        for (int attempt = 0; attempt < MAX_REFERENCE_ATTEMPTS; attempt++) {
            String reference = references.next();
            if (!bookings.existsByBookingReference(reference)) {
                return reference;
            }
        }
        throw new IllegalStateException("Could not generate a unique booking reference");
    }

    private BookingResponse toResponse(Booking booking) {
        Instant cancellableUntil = booking.getEvent().getStartsAt().minus(cutoff());
        return BookingResponse.from(booking, isCancellable(booking, clock.instant()), cancellableUntil);
    }

    private boolean isCancellable(Booking booking, Instant now) {
        return !booking.isCancelled() && booking.getEvent().getStartsAt().isAfter(now.plus(cutoff()));
    }

    private Duration cutoff() {
        return Duration.ofHours(properties.cancellationCutoffHours());
    }

    private static ResourceNotFoundException reservationNotFound() {
        return new ResourceNotFoundException("Reservation not found");
    }

    private static ResourceNotFoundException bookingNotFound() {
        return new ResourceNotFoundException("Booking not found");
    }
}
