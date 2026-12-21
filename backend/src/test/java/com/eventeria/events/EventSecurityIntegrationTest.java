package com.eventeria.events;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventSecurityIntegrationTest extends IntegrationTest {

    @Test
    void attendeeGetsForbiddenOnOrganizerEndpoints() throws Exception {
        TestUser attendee = register(Role.ATTENDEE);
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createEvent(organizer, eventBody("Concert"));

        send(post("/api/events"), attendee.token(), eventBody("Nope"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.path").value("/api/events"));
        putJson("/api/events/" + eventId, attendee.token(), eventBody("Nope")).andExpect(status().isForbidden());
        send(post("/api/events/" + eventId + "/publish"), attendee.token(), null).andExpect(status().isForbidden());
        send(get("/api/organizer/events"), attendee.token(), null).andExpect(status().isForbidden());
        send(post("/api/uploads/posters"), attendee.token(), null).andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserGetsUnauthorizedOnOrganizerEndpoints() throws Exception {
        send(post("/api/events"), null, eventBody("Nope"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        send(get("/api/organizer/events"), null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void publicEndpointsNeedNoToken() throws Exception {
        send(get("/api/events"), null, null).andExpect(status().isOk());
        send(get("/api/events/categories"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0]").value("MUSIC"));
    }

    @Test
    void organizerCannotModifyAnotherOrganizersEvent() throws Exception {
        TestUser owner = register(Role.ORGANIZER);
        TestUser other = register(Role.ORGANIZER);
        UUID eventId = createEvent(owner, eventBody("Owner event"));

        putJson("/api/events/" + eventId, other.token(), eventBody("Hijacked"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only manage your own events"));
        send(post("/api/events/" + eventId + "/publish"), other.token(), null).andExpect(status().isForbidden());
        send(get("/api/organizer/events/" + eventId), other.token(), null).andExpect(status().isForbidden());
        send(get("/api/organizer/events"), other.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        send(get("/api/organizer/events/" + eventId), owner.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Owner event"));
    }

    @Test
    void draftsAreHiddenPubliclyUntilPublished() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createEvent(organizer, eventBody("Secret gig"));

        send(get("/api/events/" + eventId), null, null).andExpect(status().isNotFound());
        send(get("/api/events"), null, null).andExpect(jsonPath("$.totalElements").value(0));

        send(post("/api/events/" + eventId + "/publish"), organizer.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        send(get("/api/events/" + eventId), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Secret gig"))
                .andExpect(jsonPath("$.organizerId").value(organizer.id().toString()));
        send(get("/api/events"), null, null).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createdEventStartsAsDraftAndAppearsInOrganizerList() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        send(post("/api/events"), organizer.token(), eventBody("Draft show"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.organizerId").value(organizer.id().toString()));
        send(get("/api/organizer/events"), organizer.token(), null)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("DRAFT"));
    }

    @Test
    void publishingTwiceIsAConflict() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Once"));

        send(post("/api/events/" + eventId + "/publish"), organizer.token(), null)
                .andExpect(status().isConflict());
    }

    @Test
    void updateChangesFields() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createEvent(organizer, eventBody("Before"));

        putJson("/api/events/" + eventId, organizer.token(), eventBody("After", "TECH", "Pune", inDays(20)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("After"))
                .andExpect(jsonPath("$.category").value("TECH"))
                .andExpect(jsonPath("$.location").value("Pune"));
    }

    @Test
    void unknownEventIsNotFound() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        putJson("/api/events/" + UUID.randomUUID(), organizer.token(), eventBody("Ghost"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
