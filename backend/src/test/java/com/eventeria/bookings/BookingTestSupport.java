package com.eventeria.bookings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.inventory.ReservationTestSupport;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.springframework.test.web.servlet.ResultActions;

public abstract class BookingTestSupport extends ReservationTestSupport {

    protected ResultActions confirm(TestUser user, UUID reservationId) throws Exception {
        return send(post("/api/reservations/" + reservationId + "/confirm"), user.token(), null);
    }

    protected ResultActions listBookings(TestUser user) throws Exception {
        return send(get("/api/bookings"), user.token(), null);
    }

    protected ResultActions fetchBooking(TestUser user, UUID bookingId) throws Exception {
        return send(get("/api/bookings/" + bookingId), user.token(), null);
    }

    protected ResultActions cancel(TestUser user, UUID bookingId) throws Exception {
        return send(post("/api/bookings/" + bookingId + "/cancel"), user.token(), null);
    }

    protected UUID book(TestUser user, UUID eventId, int quantity) throws Exception {
        UUID reservationId = reservedId(reserve(user, eventId, quantity, UUID.randomUUID().toString()));
        return UUID.fromString(read(confirm(user, reservationId).andExpect(status().isCreated())).get("id").asText());
    }

    protected int statusOf(ResultActions result) {
        return result.andReturn().getResponse().getStatus();
    }

    protected long countBookings(UUID eventId) {
        return jdbc.queryForObject("SELECT count(*) FROM bookings WHERE event_id = ?", Long.class, eventId);
    }

    protected void startEventIn(UUID eventId, Duration fromNow) {
        jdbc.update("UPDATE events SET starts_at = ? WHERE id = ?", Timestamp.from(Instant.now().plus(fromNow)), eventId);
    }

    protected <T> List<T> runConcurrently(List<Callable<T>> tasks) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(Math.min(tasks.size(), 32));
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(executor.submit(() -> {
                    go.await();
                    return task.call();
                }));
            }
            go.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    @AfterEach
    void inventoryInvariantsHold() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT i.event_id, i.capacity, i.held, i.confirmed,
                       COALESCE((SELECT sum(r.quantity) FROM reservations r
                                 WHERE r.event_id = i.event_id AND r.status = 'HELD'), 0) AS held_rows,
                       COALESCE((SELECT sum(b.quantity) FROM bookings b
                                 WHERE b.event_id = i.event_id AND b.status = 'CONFIRMED'), 0) AS confirmed_rows
                FROM ticket_inventory i
                """);
        for (Map<String, Object> row : rows) {
            int held = ((Number) row.get("held")).intValue();
            int confirmed = ((Number) row.get("confirmed")).intValue();
            assertThat(held).as("held counter").isEqualTo(((Number) row.get("held_rows")).intValue());
            assertThat(confirmed).as("confirmed counter").isEqualTo(((Number) row.get("confirmed_rows")).intValue());
            assertThat(held + confirmed).as("held + confirmed").isLessThanOrEqualTo(((Number) row.get("capacity")).intValue());
        }
    }
}
