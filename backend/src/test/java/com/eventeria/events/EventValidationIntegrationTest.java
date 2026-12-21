package com.eventeria.events;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventValidationIntegrationTest extends IntegrationTest {

    @Test
    void missingRequiredFieldsReturnFieldErrors() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        send(post("/api/events"), organizer.token(), Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/events"))
                .andExpect(jsonPath("$.fieldErrors", hasKey("title")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("category")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("location")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("startsAt")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("priceCents")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("capacity")));
    }

    @Test
    void pastStartTimeIsRejected() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        Map<String, Object> body = eventBody("Old news", "MUSIC", "Chennai", Instant.now().minusSeconds(3600));

        send(post("/api/events"), organizer.token(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("startsAt")))
                .andExpect(jsonPath("$.fieldErrors", not(hasKey("title"))));
    }

    @Test
    void negativePriceAndZeroCapacityAreRejected() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        Map<String, Object> body = eventBody("Bad numbers");
        body.put("priceCents", -1);
        body.put("capacity", 0);

        send(post("/api/events"), organizer.token(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("priceCents")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("capacity")));
    }

    @Test
    void freeEventWithZeroPriceIsAccepted() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        Map<String, Object> body = eventBody("Free entry");
        body.put("priceCents", 0);

        send(post("/api/events"), organizer.token(), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priceCents").value(0));
    }

    @Test
    void updateIsValidatedToo() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createEvent(organizer, eventBody("Valid"));
        Map<String, Object> body = eventBody("", "MUSIC", "Chennai", inDays(5));

        putJson("/api/events/" + eventId, organizer.token(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasKey("title")));
    }

    @Test
    void unknownCategoryIsABadRequest() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        Map<String, Object> body = eventBody("Odd", "NOT_A_CATEGORY", "Chennai", inDays(5));

        send(post("/api/events"), organizer.token(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
