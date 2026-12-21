package com.eventeria.bookings;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventeria.auth.entity.Role;
import com.eventeria.inventory.job.ReservationExpiryJob;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BookingConcurrencyIntegrationTest extends BookingTestSupport {

    @Autowired
    private ReservationExpiryJob job;

    @Test
    void concurrentConfirmsOfOneReservationCreateExactlyOneBooking() throws Exception {
        TestUser buyer = register(Role.ATTENDEE);
        UUID eventId = publishedEvent(10);
        UUID reservationId = reservedId(reserve(buyer, eventId, 2, "k1"));

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            tasks.add(() -> statusOf(confirm(buyer, reservationId)));
        }
        List<Integer> statuses = runConcurrently(tasks);

        assertThat(statuses.stream().filter(s -> s == 201)).hasSize(1);
        assertThat(statuses.stream().filter(s -> s == 200)).hasSize(23);
        assertThat(countBookings(eventId)).isEqualTo(1);
        assertThat(confirmed(eventId)).isEqualTo(2);
        assertThat(held(eventId)).isZero();
    }

    @Test
    void concurrentCancelsReleaseTheTicketsOnlyOnce() throws Exception {
        TestUser buyer = register(Role.ATTENDEE);
        UUID eventId = publishedEvent(5);
        UUID bookingId = book(buyer, eventId, 2);
        book(register(Role.ATTENDEE), eventId, 3);

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            tasks.add(() -> statusOf(cancel(buyer, bookingId)));
        }

        assertThat(runConcurrently(tasks)).allMatch(status -> status == 200);
        assertThat(confirmed(eventId)).isEqualTo(3);
        assertThat(availableTickets(eventId)).isEqualTo(2);
    }

    @Test
    void confirmRacingWithReleaseHasExactlyOneWinnerPerReservation() throws Exception {
        UUID eventId = publishedEvent(20);
        List<TestUser> buyers = insertAttendees(20);
        List<UUID> reservations = new ArrayList<>();
        for (int i = 0; i < buyers.size(); i++) {
            reservations.add(reservedId(reserve(buyers.get(i), eventId, 1, "race-" + i)));
        }

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < buyers.size(); i++) {
            TestUser buyer = buyers.get(i);
            UUID reservationId = reservations.get(i);
            tasks.add(() -> statusOf(confirm(buyer, reservationId)));
            tasks.add(() -> statusOf(release(buyer, reservationId)));
        }
        List<Integer> statuses = runConcurrently(tasks);

        int confirms = 0;
        for (int i = 0; i < statuses.size(); i += 2) {
            boolean confirmed = statuses.get(i) == 201;
            boolean released = statuses.get(i + 1) == 204;
            assertThat(confirmed ^ released).as("exactly one of confirm/release wins for reservation %d", i / 2).isTrue();
            assertThat(confirmed ? statuses.get(i + 1) : statuses.get(i)).isEqualTo(409);
            confirms += confirmed ? 1 : 0;
        }
        assertThat(confirmed(eventId)).isEqualTo(confirms);
        assertThat(held(eventId)).isZero();
        assertThat(countBookings(eventId)).isEqualTo(confirms);
    }

    @Test
    void confirmRacingWithTheExpiryJobStaysConsistent() throws Exception {
        UUID eventId = publishedEvent(20);
        List<TestUser> buyers = insertAttendees(20);
        List<UUID> reservations = new ArrayList<>();
        for (int i = 0; i < buyers.size(); i++) {
            reservations.add(reservedId(reserve(buyers.get(i), eventId, 1, "expiry-" + i)));
        }
        straddleExpiry(eventId);

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < buyers.size(); i++) {
            TestUser buyer = buyers.get(i);
            UUID reservationId = reservations.get(i);
            tasks.add(() -> statusOf(confirm(buyer, reservationId)));
            tasks.add(() -> {
                job.expireDueHolds();
                return 0;
            });
        }
        List<Integer> statuses = runConcurrently(tasks);

        long confirmedCount = statuses.stream().filter(status -> status == 201).count();
        assertThat(statuses).allMatch(status -> status == 201 || status == 409 || status == 0);
        assertThat(confirmed(eventId)).isEqualTo((int) confirmedCount);
        assertThat(countBookings(eventId)).isEqualTo(confirmedCount);
        System.out.printf("confirm vs expiry job -> %d confirmed, %d rejected as expired%n",
                confirmedCount, statuses.stream().filter(status -> status == 409).count());
    }

    @Test
    void mixedReserveConfirmReleaseAndCancelNeverBreakTheCounters() throws Exception {
        UUID eventId = publishedEvent(30);
        List<TestUser> buyers = insertAttendees(80);
        Random random = new Random(7);

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < buyers.size(); i++) {
            TestUser buyer = buyers.get(i);
            int quantity = 1 + random.nextInt(3);
            int action = random.nextInt(4);
            String key = "mixed-" + i;
            tasks.add(() -> {
                var reserved = reserve(buyer, eventId, quantity, key);
                if (statusOf(reserved) != 201) {
                    return 0;
                }
                UUID reservationId = reservedId(reserved);
                switch (action) {
                    case 0 -> release(buyer, reservationId);
                    case 1 -> confirm(buyer, reservationId);
                    case 2 -> {
                        confirm(buyer, reservationId);
                        job.expireDueHolds();
                    }
                    default -> {
                        var booking = confirm(buyer, reservationId);
                        if (statusOf(booking) == 201) {
                            cancel(buyer, UUID.fromString(read(booking).get("id").asText()));
                        }
                    }
                }
                return 1;
            });
        }
        runConcurrently(tasks);

        assertThat(held(eventId) + confirmed(eventId)).isLessThanOrEqualTo(30);
    }

    private void straddleExpiry(UUID eventId) {
        Instant earliest = jdbc.queryForObject(
                "SELECT min(expires_at) FROM reservations WHERE event_id = ?", Timestamp.class, eventId).toInstant();
        Instant target = earliest.minus(Duration.ofMillis(60));
        clock.advance(Duration.between(Instant.now(), target));
    }
}
