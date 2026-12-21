package com.eventeria.events;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import com.eventeria.auth.repository.UserRepository;
import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.entity.EventStatus;
import com.eventeria.events.repository.EventRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class EventFilterIntegrationTest extends IntegrationTest {

    private static final LocalDate BASE = LocalDate.now(ZoneOffset.UTC).plusDays(30);

    @Autowired
    private EventRepository events;

    @Autowired
    private UserRepository users;

    private TestUser organizer;

    @BeforeEach
    void seed() throws Exception {
        organizer = register(Role.ORGANIZER);
        publish("Rock Night", "MUSIC", "Chennai", BASE.plusDays(1));
        publish("Java Summit", "TECH", "Bengaluru", BASE.plusDays(3));
        publish("Rust Workshop", "WORKSHOP", "Bengaluru", BASE.plusDays(5));
        publish("Jazz Evening", "MUSIC", "Mumbai", BASE.plusDays(7));
        createEvent(organizer, eventBody("Unpublished Draft", "MUSIC", "Chennai", BASE.plusDays(2).atStartOfDay()
                .toInstant(ZoneOffset.UTC)));
        events.save(Event.builder()
                .organizer(users.getReferenceById(organizer.id()))
                .title("Past Gala")
                .category(EventCategory.MUSIC)
                .location("Chennai")
                .startsAt(Instant.now().minusSeconds(86_400))
                .priceCents(0)
                .capacity(10)
                .status(EventStatus.PUBLISHED)
                .build());
    }

    private void publish(String title, String category, String location, LocalDate day) throws Exception {
        createPublishedEvent(organizer, eventBody(title, category, location,
                day.atTime(12, 0).toInstant(ZoneOffset.UTC)));
    }

    private ResultActions list(String query) throws Exception {
        return send(get("/api/events" + query), null, null).andExpect(status().isOk());
    }

    @Test
    void listsOnlyPublishedUpcomingEventsSortedByStartTime() throws Exception {
        list("")
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[*].title")
                        .value(contains("Rock Night", "Java Summit", "Rust Workshop", "Jazz Evening")));
    }

    @Test
    void searchesTitleCaseInsensitively() throws Exception {
        list("?q=jAvA").andExpect(jsonPath("$.content[*].title").value(contains("Java Summit")));
    }

    @Test
    void treatsLikeWildcardsInSearchAsLiteralText() throws Exception {
        list("?q=%25").andExpect(jsonPath("$.content").value(empty()));
        list("?q=_").andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void filtersByCategory() throws Exception {
        list("?category=MUSIC")
                .andExpect(jsonPath("$.content[*].title").value(contains("Rock Night", "Jazz Evening")));
    }

    @Test
    void filtersByLocationCaseInsensitively() throws Exception {
        list("?location=BENGAL")
                .andExpect(jsonPath("$.content[*].title").value(contains("Java Summit", "Rust Workshop")));
    }

    @Test
    void filtersByDateRangeInclusively() throws Exception {
        list("?from=" + BASE.plusDays(3) + "&to=" + BASE.plusDays(5))
                .andExpect(jsonPath("$.content[*].title").value(contains("Java Summit", "Rust Workshop")));
        list("?from=" + BASE.plusDays(6)).andExpect(jsonPath("$.content[*].title").value(contains("Jazz Evening")));
        list("?to=" + BASE.plusDays(1)).andExpect(jsonPath("$.content[*].title").value(contains("Rock Night")));
    }

    @Test
    void combinesFilters() throws Exception {
        list("?category=MUSIC&location=mumbai&from=" + BASE)
                .andExpect(jsonPath("$.content[*].title").value(contains("Jazz Evening")));
        list("?category=TECH&location=chennai").andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void rejectsInvertedDateRange() throws Exception {
        send(get("/api/events?from=" + BASE.plusDays(5) + "&to=" + BASE), null, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void paginates() throws Exception {
        list("?size=3&page=0")
                .andExpect(jsonPath("$.content[*].title").value(contains("Rock Night", "Java Summit", "Rust Workshop")))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.page").value(0));
        list("?size=3&page=1")
                .andExpect(jsonPath("$.content[*].title").value(contains("Jazz Evening")))
                .andExpect(jsonPath("$.page").value(1));
        list("?size=3&page=5").andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void invalidCategoryIsABadRequest() throws Exception {
        send(get("/api/events?category=BOGUS"), null, null).andExpect(status().isBadRequest());
    }
}
