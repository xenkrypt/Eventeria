package com.eventeria.bookings.controller;

import com.eventeria.bookings.dto.BookingResponse;
import com.eventeria.bookings.service.BookingResult;
import com.eventeria.bookings.service.BookingService;
import com.eventeria.common.security.AuthenticatedUser;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/reservations/{reservationId}/confirm")
    public ResponseEntity<BookingResponse> confirm(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID reservationId) {
        BookingResult result = bookingService.confirm(user.id(), reservationId);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.booking());
    }

    @GetMapping("/bookings")
    public List<BookingResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.list(user.id());
    }

    @GetMapping("/bookings/{id}")
    public BookingResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return bookingService.get(user.id(), id);
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return bookingService.cancel(user.id(), id);
    }
}
