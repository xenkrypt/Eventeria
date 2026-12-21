package com.eventeria.inventory.service;

import com.eventeria.auth.repository.UserRepository;
import com.eventeria.common.exception.BadRequestException;
import com.eventeria.common.exception.ConflictException;
import com.eventeria.common.exception.ResourceNotFoundException;
import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventStatus;
import com.eventeria.events.repository.EventRepository;
import com.eventeria.inventory.config.ReservationProperties;
import com.eventeria.inventory.dto.ReservationResponse;
import com.eventeria.inventory.entity.Reservation;
import com.eventeria.inventory.entity.ReservationStatus;
import com.eventeria.inventory.entity.TicketInventory;
import com.eventeria.inventory.repository.ReservationRepository;
import com.eventeria.inventory.repository.TicketInventoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("[A-Za-z0-9._:-]{1,100}");

    private final ReservationRepository reservations;
    private final TicketInventoryRepository inventories;
    private final EventRepository events;
    private final UserRepository users;
    private final ExpiredHoldReleaser releaser;
    private final ReservationProperties properties;
    private final Clock clock;

    @Transactional
    public ReservationResult reserve(UUID userId, UUID eventId, int quantity, String idempotencyKey) {
        validate(quantity, idempotencyKey);

        // Serialises requests carrying the same key, so a duplicate always sees the first one's reservation.
        reservations.lockIdempotencyKey(userId + ":" + idempotencyKey);
        var existing = reservations.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), eventId, quantity);
        }

        Event event = events.findById(eventId)
                .filter(candidate -> candidate.getStatus() == EventStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        Instant now = clock.instant();
        if (!event.getStartsAt().isAfter(now)) {
            throw new ConflictException("Reservations are closed because this event has already started");
        }

        TicketInventory inventory = inventories.findForUpdate(eventId)
                .orElseThrow(() -> new ConflictException("Tickets are not on sale for this event"));
        releaser.releaseExpired(inventory);
        if (inventory.available() < quantity) {
            throw new ConflictException(shortageMessage(inventory.available()));
        }
        inventory.hold(quantity);

        Reservation saved = reservations.save(Reservation.builder()
                .event(event)
                .user(users.getReferenceById(userId))
                .quantity(quantity)
                .status(ReservationStatus.HELD)
                .expiresAt(now.plus(properties.holdDuration()))
                .idempotencyKey(idempotencyKey)
                .build());
        return new ReservationResult(ReservationResponse.from(saved), true);
    }

    @Transactional(readOnly = true)
    public ReservationResponse get(UUID userId, UUID reservationId) {
        return reservations.findByIdAndUserId(reservationId, userId)
                .map(ReservationResponse::from)
                .orElseThrow(ReservationService::notFound);
    }

    @Transactional
    public void release(UUID userId, UUID reservationId) {
        UUID eventId = reservations.findEventIdByIdAndUserId(reservationId, userId)
                .orElseThrow(ReservationService::notFound);
        TicketInventory inventory = inventories.findForUpdate(eventId).orElseThrow(ReservationService::notFound);
        Reservation reservation = reservations.findById(reservationId).orElseThrow(ReservationService::notFound);
        if (!reservation.isHeld()) {
            throw new ConflictException("This reservation is no longer active");
        }
        reservation.cancel();
        inventory.release(reservation.getQuantity());
    }

    private void validate(int quantity, String idempotencyKey) {
        if (idempotencyKey == null || !IDEMPOTENCY_KEY.matcher(idempotencyKey).matches()) {
            throw new BadRequestException(
                    "Idempotency-Key header is required (1-100 letters, digits, '.', '_', ':' or '-')");
        }
        if (quantity > properties.maxPerReservation()) {
            throw new BadRequestException(
                    "You can reserve at most " + properties.maxPerReservation() + " tickets at a time");
        }
    }

    private static ReservationResult replay(Reservation existing, UUID eventId, int quantity) {
        if (!existing.getEvent().getId().equals(eventId) || existing.getQuantity() != quantity) {
            throw new ConflictException("This Idempotency-Key was already used for a different request");
        }
        return new ReservationResult(ReservationResponse.from(existing), false);
    }

    private static String shortageMessage(int available) {
        return switch (available) {
            case 0 -> "Sorry, this event is sold out";
            case 1 -> "Only 1 ticket is left";
            default -> "Only " + available + " tickets are left";
        };
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Reservation not found");
    }
}
