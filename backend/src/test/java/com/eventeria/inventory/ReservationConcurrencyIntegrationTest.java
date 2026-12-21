package com.eventeria.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class ReservationConcurrencyIntegrationTest extends ReservationTestSupport {

    private record Outcome(int status, int quantity, String reservationId) {}

    @Test
    void fiveHundredBuyersForHundredTicketsGiveExactlyHundredWinners() throws Exception {
        UUID eventId = publishedEvent(100);
        List<TestUser> buyers = insertAttendees(500);

        List<Outcome> outcomes = raceOnce(buyers, 64, (user, index) -> attempt(user, eventId, 1, "key-" + index));

        long created = outcomes.stream().filter(o -> o.status() == 201).count();
        long rejected = outcomes.stream().filter(o -> o.status() == 409).count();
        System.out.printf("500 requests for 100 tickets -> %d created, %d rejected, held=%d, confirmed=%d%n",
                created, rejected, held(eventId), confirmed(eventId));
        assertThat(created).isEqualTo(100);
        assertThat(rejected).isEqualTo(400);
        assertThat(held(eventId)).isEqualTo(100);
        assertThat(held(eventId) + confirmed(eventId)).isLessThanOrEqualTo(100);
        assertThat(countReservations(eventId)).isEqualTo(100);
        assertThat(availableTickets(eventId)).isZero();
    }

    @Test
    void mixedQuantitiesNeverOversell() throws Exception {
        UUID eventId = publishedEvent(100);
        List<TestUser> buyers = insertAttendees(150);
        Random random = new Random(42);
        List<Integer> quantities = buyers.stream().map(user -> 1 + random.nextInt(6)).toList();

        List<Outcome> outcomes =
                raceOnce(buyers, 48, (user, index) -> attempt(user, eventId, quantities.get(index), "mixed-" + index));

        int sold = outcomes.stream().filter(o -> o.status() == 201).mapToInt(Outcome::quantity).sum();
        assertThat(outcomes).allMatch(o -> o.status() == 201 || o.status() == 409);
        assertThat(sold).isLessThanOrEqualTo(100);
        assertThat(held(eventId)).isEqualTo(sold);
        assertThat(held(eventId) + confirmed(eventId)).isLessThanOrEqualTo(100);
        Integer storedTotal = jdbc.queryForObject(
                "SELECT COALESCE(sum(quantity), 0) FROM reservations WHERE event_id = ? AND status = 'HELD'",
                Integer.class, eventId);
        assertThat(storedTotal).isEqualTo(sold);
    }

    @Test
    void usersRacingForTheLastTicketGiveOneWinner() throws Exception {
        UUID eventId = publishedEvent(1);
        List<TestUser> buyers = insertAttendees(25);

        List<Outcome> outcomes = raceOnce(buyers, 25, (user, index) -> attempt(user, eventId, 1, "last-" + index));

        assertThat(outcomes.stream().filter(o -> o.status() == 201)).hasSize(1);
        assertThat(outcomes.stream().filter(o -> o.status() == 409)).hasSize(24);
        assertThat(held(eventId)).isEqualTo(1);
    }

    @Test
    void concurrentRequestsWithTheSameKeyCreateOneReservation() throws Exception {
        UUID eventId = publishedEvent(100);
        TestUser buyer = insertAttendees(1).get(0);

        List<Outcome> outcomes = raceOnce(
                Collections.nCopies(20, buyer), 20, (user, index) -> attempt(user, eventId, 2, "same-key"));

        assertThat(outcomes.stream().filter(o -> o.status() == 201)).hasSize(1);
        assertThat(outcomes.stream().filter(o -> o.status() == 200)).hasSize(19);
        assertThat(outcomes.stream().map(Outcome::reservationId).distinct()).hasSize(1);
        assertThat(countReservations(eventId)).isEqualTo(1);
        assertThat(held(eventId)).isEqualTo(2);
    }

    private interface Attempt {

        Outcome run(TestUser user, int index) throws Exception;
    }

    private Outcome attempt(TestUser user, UUID eventId, int quantity, String key) throws Exception {
        var response = reserve(user, eventId, quantity, key).andReturn().getResponse();
        String id = null;
        if (response.getStatus() == 200 || response.getStatus() == 201) {
            JsonNode body = json.readTree(response.getContentAsString());
            id = body.get("id").asText();
        }
        return new Outcome(response.getStatus(), quantity, id);
    }

    private List<Outcome> raceOnce(List<TestUser> users, int threads, Attempt attempt) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(Math.min(threads, users.size()));
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < users.size(); i++) {
                int index = i;
                TestUser user = users.get(i);
                Callable<Outcome> task = () -> {
                    ready.countDown();
                    go.await();
                    return attempt.run(user, index);
                };
                futures.add(pool.submit(task));
            }
            ready.await();
            go.countDown();
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> future : futures) {
                outcomes.add(future.get());
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }
}
