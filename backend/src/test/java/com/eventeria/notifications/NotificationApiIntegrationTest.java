package com.eventeria.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.eventeria.messaging.MessagingTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificationApiIntegrationTest extends MessagingTestSupport {

    private TestUser alice;
    private TestUser bob;

    @BeforeEach
    void setUp() throws Exception {
        alice = register(Role.ATTENDEE);
        bob = register(Role.ORGANIZER);
    }

    private UUID insert(TestUser user, String message, boolean read, int minutesAgo) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO notifications (id, user_id, type, message, read, created_at) VALUES (?, ?, 'BOOKING_CONFIRMED', ?, ?, ?)",
                id, user.id(), message, read, Timestamp.from(Instant.now().minusSeconds(minutesAgo * 60L)));
        return id;
    }

    @Test
    void unreadCountOnlyCountsTheCallersUnreadNotifications() throws Exception {
        insert(alice, "a1", false, 3);
        insert(alice, "a2", false, 2);
        insert(alice, "a3", true, 1);
        insert(bob, "b1", false, 1);

        send(get("/api/notifications/unread-count"), alice.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));
        send(get("/api/notifications/unread-count"), bob.token(), null).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void listIsNewestFirstPaginatedAndCanFilterUnread() throws Exception {
        insert(alice, "oldest", true, 30);
        insert(alice, "middle", false, 20);
        insert(alice, "newest", false, 10);
        insert(bob, "not mine", false, 5);

        JsonNode all = read(send(get("/api/notifications?size=2"), alice.token(), null).andExpect(status().isOk()));
        assertThat(all.get("totalElements").asInt()).isEqualTo(3);
        assertThat(all.get("totalPages").asInt()).isEqualTo(2);
        assertThat(all.get("content").get(0).get("message").asText()).isEqualTo("newest");
        assertThat(all.get("content").get(1).get("message").asText()).isEqualTo("middle");

        JsonNode second = read(send(get("/api/notifications?size=2&page=1"), alice.token(), null));
        assertThat(second.get("content")).hasSize(1);
        assertThat(second.get("content").get(0).get("message").asText()).isEqualTo("oldest");

        JsonNode unread = read(send(get("/api/notifications?unreadOnly=true"), alice.token(), null));
        assertThat(unread.get("content")).hasSize(2);
        assertThat(unread.get("content")).allSatisfy(item -> assertThat(item.get("read").asBoolean()).isFalse());
    }

    @Test
    void markingOneNotificationReadUpdatesTheCount() throws Exception {
        UUID id = insert(alice, "a1", false, 2);
        insert(alice, "a2", false, 1);

        send(post("/api/notifications/" + id + "/read"), alice.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.id").value(id.toString()));
        send(post("/api/notifications/" + id + "/read"), alice.token(), null).andExpect(status().isOk());

        send(get("/api/notifications/unread-count"), alice.token(), null).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void markAllReadClearsOnlyTheCallersNotifications() throws Exception {
        insert(alice, "a1", false, 2);
        insert(alice, "a2", false, 1);
        insert(bob, "b1", false, 1);

        send(post("/api/notifications/read-all"), alice.token(), null).andExpect(status().isNoContent());

        send(get("/api/notifications/unread-count"), alice.token(), null).andExpect(jsonPath("$.count").value(0));
        send(get("/api/notifications/unread-count"), bob.token(), null).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void otherUsersCannotReadSomeoneElsesNotifications() throws Exception {
        UUID id = insert(alice, "private", false, 1);

        send(post("/api/notifications/" + id + "/read"), bob.token(), null).andExpect(status().isNotFound());
        send(post("/api/notifications/" + UUID.randomUUID() + "/read"), alice.token(), null).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("SELECT read FROM notifications WHERE id = ?", Boolean.class, id)).isFalse();
        JsonNode bobsList = read(send(get("/api/notifications"), bob.token(), null));
        assertThat(bobsList.get("content")).isEmpty();
    }

    @Test
    void anonymousCallersAreRejected() throws Exception {
        send(get("/api/notifications"), null, null).andExpect(status().isUnauthorized());
        send(get("/api/notifications/unread-count"), null, null).andExpect(status().isUnauthorized());
        send(post("/api/notifications/read-all"), null, null).andExpect(status().isUnauthorized());
    }
}
