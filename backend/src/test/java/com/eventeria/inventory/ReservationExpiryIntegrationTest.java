package com.eventeria.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.eventeria.inventory.job.ReservationExpiryJob;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReservationExpiryIntegrationTest extends ReservationTestSupport {

    private static final Duration PAST_HOLD = Duration.ofMinutes(6);

    @Autowired
    private ReservationExpiryJob job;

    private TestUser attendee;
    private UUID eventId;

    @BeforeEach
    void setUp() throws Exception {
        attendee = register(Role.ATTENDEE);
        eventId = publishedEvent(5);
    }

    @Test
    void jobExpiresDueHoldsAndReturnsTheirTickets() throws Exception {
        UUID reservationId = reservedId(reserve(attendee, eventId, 3, "job"));

        job.expireDueHolds();
        assertThat(held(eventId)).isEqualTo(3);

        clock.advance(PAST_HOLD);
        job.expireDueHolds();

        assertThat(held(eventId)).isZero();
        assertThat(availableTickets(eventId)).isEqualTo(5);
        fetch(attendee, reservationId).andExpect(jsonPath("$.status").value("EXPIRED"));

        job.expireDueHolds();
        assertThat(held(eventId)).isZero();
    }

    @Test
    void reserveLazilyReleasesExpiredHoldsBeforeCheckingAvailability() throws Exception {
        UUID stale = reservedId(reserve(attendee, eventId, 5, "stale"));
        reserve(register(Role.ATTENDEE), eventId, 1, "blocked").andExpect(status().isConflict());

        clock.advance(PAST_HOLD);
        reserve(register(Role.ATTENDEE), eventId, 4, "fresh").andExpect(status().isCreated());

        assertThat(held(eventId)).isEqualTo(4);
        fetch(attendee, stale).andExpect(jsonPath("$.status").value("EXPIRED"));
    }

    @Test
    void holdsThatHaveNotExpiredAreLeftAlone() throws Exception {
        reserve(attendee, eventId, 2, "active").andExpect(status().isCreated());

        clock.advance(Duration.ofMinutes(4));
        job.expireDueHolds();

        assertThat(held(eventId)).isEqualTo(2);
    }

    @Test
    void releasedHoldsAreNotReleasedAgainByTheJob() throws Exception {
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "released"));
        reserve(register(Role.ATTENDEE), eventId, 1, "kept").andExpect(status().isCreated());
        release(attendee, reservationId).andExpect(status().isNoContent());

        clock.advance(PAST_HOLD);
        job.expireDueHolds();

        assertThat(held(eventId)).isZero();
        fetch(attendee, reservationId).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void expiredHoldsCannotBeReleasedAgain() throws Exception {
        UUID reservationId = reservedId(reserve(attendee, eventId, 2, "expired"));
        reserve(register(Role.ATTENDEE), eventId, 1, "kept").andExpect(status().isCreated());

        clock.advance(PAST_HOLD);
        job.expireDueHolds();
        release(attendee, reservationId).andExpect(status().isConflict());

        assertThat(held(eventId)).isZero();
    }
}
