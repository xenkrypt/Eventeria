package com.eventeria.inventory.controller;

import com.eventeria.common.security.AuthenticatedUser;
import com.eventeria.inventory.dto.ReservationRequest;
import com.eventeria.inventory.dto.ReservationResponse;
import com.eventeria.inventory.service.ReservationResult;
import com.eventeria.inventory.service.ReservationService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping("/events/{eventId}/reservations")
    public ResponseEntity<ReservationResponse> reserve(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID eventId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReservationRequest request) {
        ReservationResult result = reservationService.reserve(user.id(), eventId, request.quantity(), idempotencyKey);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.reservation());
    }

    @GetMapping("/reservations/{id}")
    public ReservationResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return reservationService.get(user.id(), id);
    }

    @DeleteMapping("/reservations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        reservationService.release(user.id(), id);
    }
}
