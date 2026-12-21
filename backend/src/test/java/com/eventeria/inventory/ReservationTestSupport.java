package com.eventeria.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

public abstract class ReservationTestSupport extends IntegrationTest {

    protected UUID publishedEvent(int capacity) throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        var body = eventBody("Concert " + UUID.randomUUID());
        body.put("capacity", capacity);
        return createPublishedEvent(organizer, body);
    }

    protected ResultActions reserve(TestUser user, UUID eventId, int quantity, String key) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/events/" + eventId + "/reservations");
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return send(request, user.token(), Map.of("quantity", quantity));
    }

    protected ResultActions fetch(TestUser user, UUID reservationId) throws Exception {
        return send(get("/api/reservations/" + reservationId), user.token(), null);
    }

    protected ResultActions release(TestUser user, UUID reservationId) throws Exception {
        return send(delete("/api/reservations/" + reservationId), user.token(), null);
    }

    protected UUID reservedId(ResultActions result) throws Exception {
        JsonNode body = read(result);
        return UUID.fromString(body.get("id").asText());
    }

    protected int held(UUID eventId) {
        return inventoryColumn("held", eventId);
    }

    protected int confirmed(UUID eventId) {
        return inventoryColumn("confirmed", eventId);
    }

    protected int availableTickets(UUID eventId) throws Exception {
        return read(send(get("/api/events/" + eventId), null, null)).get("availableTickets").asInt();
    }

    protected long countReservations(UUID eventId) {
        return jdbc.queryForObject("SELECT count(*) FROM reservations WHERE event_id = ?", Long.class, eventId);
    }

    private int inventoryColumn(String column, UUID eventId) {
        return jdbc.queryForObject("SELECT " + column + " FROM ticket_inventory WHERE event_id = ?", Integer.class, eventId);
    }
}
