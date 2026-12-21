package com.eventeria.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationApiIntegrationTest extends ReservationTestSupport {

    private TestUser attendee;
    private UUID eventId;

    @BeforeEach
    void setUp() throws Exception {
        attendee = register(Role.ATTENDEE);
        eventId = publishedEvent(10);
    }

    @Test
    void reservingHoldsTicketsAndReturnsTheReservation() throws Exception {
        reserve(attendee, eventId, 3, "first")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.quantity").value(3))
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.totalCents").value(4500))
                .andExpect(jsonPath("$.expiresAt").exists());

        assertThat(held(eventId)).isEqualTo(3);
        assertThat(availableTickets(eventId)).isEqualTo(7);
    }

    @Test
    void retryWithTheSameKeyReturnsTheOriginalReservation() throws Exception {
        UUID first = reservedId(reserve(attendee, eventId, 2, "retry").andExpect(status().isCreated()));

        UUID second = reservedId(reserve(attendee, eventId, 2, "retry").andExpect(status().isOk()));

        assertThat(second).isEqualTo(first);
        assertThat(countReservations(eventId)).isEqualTo(1);
        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void sameKeyWithADifferentRequestIsRejected() throws Exception {
        reserve(attendee, eventId, 2, "reuse").andExpect(status().isCreated());

        reserve(attendee, eventId, 3, "reuse").andExpect(status().isConflict());
        reserve(attendee, publishedEvent(10), 2, "reuse").andExpect(status().isConflict());
        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void keysAreScopedPerUser() throws Exception {
        TestUser other = register(Role.ATTENDEE);

        reserve(attendee, eventId, 1, "shared").andExpect(status().isCreated());
        reserve(other, eventId, 1, "shared").andExpect(status().isCreated());

        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void missingOrInvalidKeyIsABadRequest() throws Exception {
        reserve(attendee, eventId, 1, null).andExpect(status().isBadRequest());
        reserve(attendee, eventId, 1, "has spaces").andExpect(status().isBadRequest());
        reserve(attendee, eventId, 1, "k".repeat(101)).andExpect(status().isBadRequest());
        assertThat(held(eventId)).isZero();
    }

    @Test
    void quantityIsValidated() throws Exception {
        reserve(attendee, eventId, 0, "zero")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity").value("Quantity must be at least 1"));
        reserve(attendee, eventId, 7, "too-many")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You can reserve at most 6 tickets at a time"));
        send(post("/api/events/" + eventId + "/reservations").header("Idempotency-Key", "empty"), attendee.token(),
                Map.of()).andExpect(status().isBadRequest());
    }

    @Test
    void notEnoughTicketsIsAConflictWithAClearMessage() throws Exception {
        reserve(attendee, eventId, 6, "a").andExpect(status().isCreated());
        reserve(attendee, eventId, 3, "b").andExpect(status().isCreated());

        reserve(attendee, eventId, 2, "c")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only 1 ticket is left"));
        reserve(attendee, eventId, 1, "d").andExpect(status().isCreated());
        reserve(attendee, eventId, 1, "e")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Sorry, this event is sold out"));
        assertThat(availableTickets(eventId)).isZero();
    }

    @Test
    void onlyPublishedUpcomingEventsCanBeReserved() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID draft = createEvent(organizer, eventBody("Draft"));
        reserve(attendee, draft, 1, "draft").andExpect(status().isNotFound());
        reserve(attendee, UUID.randomUUID(), 1, "missing").andExpect(status().isNotFound());

        jdbc.update("UPDATE events SET starts_at = now() - interval '1 hour' WHERE id = ?", eventId);
        reserve(attendee, eventId, 1, "late").andExpect(status().isConflict());
    }

    @Test
    void organizersAndAnonymousUsersCannotReserve() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        reserve(organizer, eventId, 1, "org").andExpect(status().isForbidden());
        send(post("/api/events/" + eventId + "/reservations").header("Idempotency-Key", "anon"), null,
                Map.of("quantity", 1)).andExpect(status().isUnauthorized());
        assertThat(held(eventId)).isZero();
    }

    @Test
    void usersCannotReadOrReleaseOthersReservations() throws Exception {
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "mine"));
        TestUser intruder = register(Role.ATTENDEE);
        TestUser organizer = register(Role.ORGANIZER);

        fetch(intruder, reservationId).andExpect(status().isNotFound());
        release(intruder, reservationId).andExpect(status().isNotFound());
        fetch(organizer, reservationId).andExpect(status().isForbidden());
        release(organizer, reservationId).andExpect(status().isForbidden());
        send(get("/api/reservations/" + reservationId), null, null).andExpect(status().isUnauthorized());

        fetch(attendee, reservationId).andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(2));
        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void releasingReturnsTicketsExactlyOnce() throws Exception {
        UUID reservationId = reservedId(reserve(attendee, eventId, 4, "release"));
        reserve(register(Role.ATTENDEE), eventId, 2, "other").andExpect(status().isCreated());

        release(attendee, reservationId).andExpect(status().isNoContent());
        assertThat(held(eventId)).isEqualTo(2);
        assertThat(availableTickets(eventId)).isEqualTo(8);

        release(attendee, reservationId).andExpect(status().isConflict());
        assertThat(held(eventId)).isEqualTo(2);
        fetch(attendee, reservationId).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void availabilityIsPublishedWithEventsAndHiddenForDrafts() throws Exception {
        reserve(attendee, eventId, 4, "avail").andExpect(status().isCreated());

        send(get("/api/events/" + eventId), null, null)
                .andExpect(jsonPath("$.availableTickets").value(6))
                .andExpect(jsonPath("$.capacity").value(10));
        send(get("/api/events"), null, null).andExpect(jsonPath("$.content[0].availableTickets").value(6));
    }

    @Test
    void capacityIsLockedOncePublished() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        var body = eventBody("Locked");
        UUID draft = createEvent(organizer, body);
        body.put("capacity", 50);
        putJson("/api/events/" + draft, organizer.token(), body).andExpect(status().isOk());
        send(post("/api/events/" + draft + "/publish"), organizer.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableTickets").value(50));

        body.put("capacity", 60);
        putJson("/api/events/" + draft, organizer.token(), body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Capacity cannot be changed once an event is published"));
        body.put("capacity", 50);
        body.put("title", "Renamed");
        putJson("/api/events/" + draft, organizer.token(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"));
    }
}
