package com.eventeria.bookings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.eventeria.inventory.job.ReservationExpiryJob;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BookingApiIntegrationTest extends BookingTestSupport {

    private static final String REFERENCE = "EVT-[A-HJ-KM-NP-Z2-9]{8}";

    @Autowired
    private ReservationExpiryJob job;

    private TestUser attendee;

    @BeforeEach
    void setUp() throws Exception {
        attendee = register(Role.ATTENDEE);
    }

    @Test
    void confirmMovesTicketsFromHeldToConfirmedAndCreatesOneBooking() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(attendee, eventId, 3, "k1"));
        assertThat(held(eventId)).isEqualTo(3);

        confirm(attendee, reservationId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.quantity").value(3))
                .andExpect(jsonPath("$.totalCents").value(4500))
                .andExpect(jsonPath("$.bookingReference").value(org.hamcrest.Matchers.matchesPattern(REFERENCE)))
                .andExpect(jsonPath("$.cancellable").value(true))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.cancelledAt").doesNotExist())
                .andExpect(jsonPath("$.cancellableUntil").exists())
                .andExpect(jsonPath("$.event.id").value(eventId.toString()))
                .andExpect(jsonPath("$.event.title").exists())
                .andExpect(jsonPath("$.event.location").value("Chennai"));

        assertThat(held(eventId)).isZero();
        assertThat(confirmed(eventId)).isEqualTo(3);
        assertThat(availableTickets(eventId)).isEqualTo(7);
        assertThat(countBookings(eventId)).isEqualTo(1);
        fetch(attendee, reservationId).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void confirmingAgainReturnsTheSameBookingAndCreatesNothing() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "k1"));

        String first = read(confirm(attendee, reservationId).andExpect(status().isCreated())).get("id").asText();
        String second = read(confirm(attendee, reservationId).andExpect(status().isOk())).get("id").asText();

        assertThat(second).isEqualTo(first);
        assertThat(countBookings(eventId)).isEqualTo(1);
        assertThat(confirmed(eventId)).isEqualTo(2);
        assertThat(held(eventId)).isZero();
    }

    @Test
    void confirmingAnExpiredHoldIsRejectedAndChangesNothing() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "k1"));

        clock.advance(Duration.ofMinutes(6));
        confirm(attendee, reservationId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("expired")));

        assertThat(countBookings(eventId)).isZero();
        assertThat(confirmed(eventId)).isZero();
        assertThat(held(eventId)).isEqualTo(2);

        job.expireDueHolds();
        confirm(attendee, reservationId).andExpect(status().isConflict());
        assertThat(held(eventId)).isZero();
        assertThat(availableTickets(eventId)).isEqualTo(10);
    }

    @Test
    void confirmingAReleasedHoldIsRejectedAndCountersStayCorrect() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "k1"));
        release(attendee, reservationId).andExpect(status().isNoContent());

        confirm(attendee, reservationId).andExpect(status().isConflict());

        assertThat(countBookings(eventId)).isZero();
        assertThat(held(eventId)).isZero();
        assertThat(confirmed(eventId)).isZero();
    }

    @Test
    void cancelReleasesTicketsSoAnotherUserCanReserveThem() throws Exception {
        UUID eventId = publishedEvent(2);
        UUID bookingId = book(attendee, eventId, 2);
        TestUser other = register(Role.ATTENDEE);
        reserve(other, eventId, 1, "blocked").andExpect(status().isConflict());

        cancel(attendee, bookingId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").exists())
                .andExpect(jsonPath("$.cancellable").value(false));

        assertThat(confirmed(eventId)).isZero();
        assertThat(availableTickets(eventId)).isEqualTo(2);
        reserve(other, eventId, 2, "after-cancel").andExpect(status().isCreated());
        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void cancellingTwiceReleasesNothingMore() throws Exception {
        UUID eventId = publishedEvent(4);
        UUID first = book(attendee, eventId, 2);
        book(register(Role.ATTENDEE), eventId, 2);

        JsonNode cancelled = read(cancel(attendee, first).andExpect(status().isOk()));
        JsonNode again = read(cancel(attendee, first).andExpect(status().isOk()));

        assertThat(again.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(again.get("cancelledAt")).isEqualTo(cancelled.get("cancelledAt"));
        assertThat(confirmed(eventId)).isEqualTo(2);
        assertThat(availableTickets(eventId)).isEqualTo(2);
    }

    @Test
    void cancellingInsideTheCutoffWindowIsRejected() throws Exception {
        UUID eventId = publishedEvent(5);
        UUID bookingId = book(attendee, eventId, 2);
        startEventIn(eventId, Duration.ofHours(23));

        fetchBooking(attendee, bookingId).andExpect(jsonPath("$.cancellable").value(false));
        cancel(attendee, bookingId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("24 hours")));

        assertThat(confirmed(eventId)).isEqualTo(2);
        fetchBooking(attendee, bookingId).andExpect(jsonPath("$.status").value("CONFIRMED"));

        startEventIn(eventId, Duration.ofHours(25));
        cancel(attendee, bookingId).andExpect(status().isOk());
        assertThat(confirmed(eventId)).isZero();
    }

    @Test
    void priceChangesAfterBookingDoNotAffectTheTotal() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID bookingId = book(attendee, eventId, 2);

        jdbc.update("UPDATE events SET price_cents = 5000 WHERE id = ?", eventId);

        fetchBooking(attendee, bookingId).andExpect(jsonPath("$.totalCents").value(3000));
        UUID reservationId = reservedId(reserve(attendee, eventId, 1, "later"));
        confirm(attendee, reservationId).andExpect(jsonPath("$.totalCents").value(5000));
    }

    @Test
    void listReturnsOnlyTheCallersBookingsNewestFirst() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID first = book(attendee, eventId, 1);
        UUID second = book(attendee, eventId, 2);
        book(register(Role.ATTENDEE), eventId, 1);

        JsonNode bookings = read(listBookings(attendee).andExpect(status().isOk()));

        assertThat(bookings).hasSize(2);
        assertThat(bookings.get(0).get("id").asText()).isEqualTo(second.toString());
        assertThat(bookings.get(1).get("id").asText()).isEqualTo(first.toString());
    }

    @Test
    void otherAttendeesCannotSeeCancelOrConfirmSomeoneElsesBooking() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID bookingId = book(attendee, eventId, 1);
        UUID reservationId = reservedId(reserve(attendee, eventId, 1, "mine"));
        TestUser intruder = register(Role.ATTENDEE);

        fetchBooking(intruder, bookingId).andExpect(status().isNotFound());
        cancel(intruder, bookingId).andExpect(status().isNotFound());
        confirm(intruder, reservationId).andExpect(status().isNotFound());

        assertThat(confirmed(eventId)).isEqualTo(1);
        assertThat(held(eventId)).isEqualTo(1);
    }

    @Test
    void organizersAndAnonymousCallersAreRejected() throws Exception {
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(attendee, eventId, 1, "k1"));
        UUID bookingId = book(attendee, eventId, 1);
        TestUser organizer = register(Role.ORGANIZER);

        confirm(organizer, reservationId).andExpect(status().isForbidden());
        listBookings(organizer).andExpect(status().isForbidden());
        cancel(organizer, bookingId).andExpect(status().isForbidden());
        confirm(anonymous(), reservationId).andExpect(status().isUnauthorized());
        listBookings(anonymous()).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownIdsReturnNotFound() throws Exception {
        confirm(attendee, UUID.randomUUID()).andExpect(status().isNotFound());
        fetchBooking(attendee, UUID.randomUUID()).andExpect(status().isNotFound());
        cancel(attendee, UUID.randomUUID()).andExpect(status().isNotFound());
    }
}
