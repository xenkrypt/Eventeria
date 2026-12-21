package com.eventeria.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class OrganizerAnalyticsApiIntegrationTest extends AnalyticsTestSupport {

    @Test
    void anEventWithoutSalesReturnsZerosAndAFullSeriesOfEmptyDays() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Quiet night"));

        JsonNode stats = read(statsRequest(organizer, eventId, null).andExpect(status().isOk()));

        assertThat(stats.get("title").asText()).isEqualTo("Quiet night");
        assertThat(stats.get("capacity").asInt()).isEqualTo(100);
        assertThat(stats.get("remainingTickets").asInt()).isEqualTo(100);
        assertThat(stats.get("ticketsSold").asLong()).isZero();
        assertThat(stats.get("soldPercent").asDouble()).isZero();
        assertThat(stats.get("statsUpdatedAt").isNull()).isTrue();
        assertThat(stats.get("dailySales")).hasSize(30);
        assertThat(stats.get("dailySales")).allSatisfy(day -> assertThat(day.get("tickets").asLong()).isZero());
    }

    @Test
    void anEventThatIsNotPublishedYetReturnsZerosInsteadOfAnError() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID draftId = createEvent(organizer, eventBody("Draft"));

        JsonNode stats = read(statsRequest(organizer, draftId, null).andExpect(status().isOk()));

        assertThat(stats.get("remainingTickets").asInt()).isZero();
        assertThat(stats.get("ticketsSold").asLong()).isZero();
        assertThat(read(bookingsRequest(organizer, draftId).andExpect(status().isOk())).get("totalElements").asLong()).isZero();
    }

    @Test
    void dailySalesAreFilledWithZerosForDaysWithoutSales() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Series"));
        TestUser buyer = attendee();
        Instant now = Instant.now();
        sendMessage(UUID.randomUUID(), payloadAt(buyer, eventId, 2, 3000, now));
        sendMessage(UUID.randomUUID(), payloadAt(buyer, eventId, 1, 1500, now.minusSeconds(3 * 86_400)));
        awaitAnalytics(2);

        JsonNode days = read(statsRequest(organizer, eventId, 7).andExpect(status().isOk())).get("dailySales");

        LocalDate today = now.atZone(ZONE).toLocalDate();
        assertThat(days).hasSize(7);
        for (int i = 0; i < 7; i++) {
            LocalDate date = today.minusDays(6 - i);
            assertThat(days.get(i).get("date").asText()).isEqualTo(date.toString());
            long expected = date.equals(today) ? 2 : date.equals(today.minusDays(3)) ? 1 : 0;
            assertThat(days.get(i).get("tickets").asLong()).as(date.toString()).isEqualTo(expected);
        }
    }

    @Test
    void theNumberOfDaysDefaultsToThirtyAndIsCappedAtNinety() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Window"));

        assertThat(read(statsRequest(organizer, eventId, null)).get("dailySales")).hasSize(30);
        assertThat(read(statsRequest(organizer, eventId, 500)).get("dailySales")).hasSize(90);
        assertThat(read(statsRequest(organizer, eventId, 0)).get("dailySales")).hasSize(1);
    }

    @Test
    void remainingTicketsAreLiveWhileSalesFiguresComeFromTheReadModel() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Live"));
        TestUser buyer = attendee();
        book(buyer, eventId, 4);
        awaitAnalytics(1);

        JsonNode stats = read(statsRequest(organizer, eventId, null));

        assertThat(stats.get("ticketsSold").asLong()).isEqualTo(4);
        assertThat(stats.get("grossCents").asLong()).isEqualTo(6000);
        assertThat(stats.get("confirmations").asInt()).isEqualTo(1);
        assertThat(stats.get("remainingTickets").asInt()).isEqualTo(96);
        assertThat(stats.get("soldPercent").asDouble()).isEqualTo(4.0);
        assertThat(stats.get("statsUpdatedAt").isNull()).isFalse();
    }

    @Test
    void theSummaryTotalsTheOrganizersOwnEventsOnly() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        TestUser other = register(Role.ORGANIZER);
        UUID busy = createPublishedEvent(organizer, eventBody("Busy"));
        createEvent(organizer, eventBody("Not yet"));
        UUID othersEvent = createPublishedEvent(other, eventBody("Elsewhere"));
        TestUser buyer = attendee();
        UUID bookingId = book(buyer, busy, 3);
        book(buyer, busy, 2);
        book(buyer, othersEvent, 5);
        cancel(buyer, bookingId);
        awaitAnalytics(4);

        JsonNode summary = read(send(get("/api/organizer/dashboard/summary"), organizer.token(), null).andExpect(status().isOk()));

        assertThat(summary.get("publishedEvents").asInt()).isEqualTo(1);
        assertThat(summary.get("ticketsSold").asLong()).isEqualTo(2);
        assertThat(summary.get("grossCents").asLong()).isEqualTo(3000);
        assertThat(summary.get("cancellations").asLong()).isEqualTo(1);
        assertThat(summary.get("remainingTickets").asLong()).isEqualTo(98);
        assertThat(summary.get("events")).hasSize(2);
        JsonNode row = StreamSupport.stream(summary.get("events").spliterator(), false)
                .filter(event -> event.get("id").asText().equals(busy.toString()))
                .findFirst().orElseThrow();
        assertThat(row.get("ticketsSold").asLong()).isEqualTo(2);
        assertThat(row.get("remainingTickets").asInt()).isEqualTo(98);
    }

    @Test
    void anOrganizerWithoutEventsGetsAnEmptySummary() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        JsonNode summary = read(send(get("/api/organizer/dashboard/summary"), organizer.token(), null).andExpect(status().isOk()));

        assertThat(summary.get("publishedEvents").asInt()).isZero();
        assertThat(summary.get("ticketsSold").asLong()).isZero();
        assertThat(summary.get("events")).isEmpty();
    }

    @Test
    void recentBookingsAreNewestFirstPaginatedAndHideTheAttendeeEmail() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Guests"));
        TestUser buyer = attendee();
        UUID first = book(buyer, eventId, 1);
        book(buyer, eventId, 2);
        cancel(buyer, first);

        JsonNode page = read(send(get("/api/organizer/events/" + eventId + "/bookings").param("size", "1"), organizer.token(), null)
                .andExpect(status().isOk()));

        assertThat(page.get("totalElements").asLong()).isEqualTo(2);
        assertThat(page.get("totalPages").asInt()).isEqualTo(2);
        JsonNode newest = page.get("content").get(0);
        assertThat(newest.get("quantity").asInt()).isEqualTo(2);
        assertThat(newest.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(newest.get("attendeeName").asText()).startsWith("User ");
        assertThat(newest.get("bookingReference").asText()).startsWith("EVT-");
        assertThat(newest.has("email")).isFalse();
        assertThat(page.toString()).doesNotContain("@example.com");

        JsonNode second = read(send(get("/api/organizer/events/" + eventId + "/bookings").param("size", "1").param("page", "1"),
                organizer.token(), null));
        assertThat(second.get("content").get(0).get("status").asText()).isEqualTo("CANCELLED");
    }

    @Test
    void anOrganizerCannotSeeAnotherOrganizersEvent() throws Exception {
        TestUser owner = register(Role.ORGANIZER);
        TestUser other = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(owner, eventBody("Private numbers"));

        statsRequest(other, eventId, null).andExpect(status().isForbidden());
        bookingsRequest(other, eventId).andExpect(status().isForbidden());
        statsRequest(owner, eventId, null).andExpect(status().isOk());
    }

    @Test
    void anUnknownEventIsNotFound() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        statsRequest(organizer, UUID.randomUUID(), null).andExpect(status().isNotFound());
        bookingsRequest(organizer, UUID.randomUUID()).andExpect(status().isNotFound());
    }

    @Test
    void attendeesAndAnonymousCallersAreRejected() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        UUID eventId = createPublishedEvent(organizer, eventBody("Closed"));
        TestUser attendee = attendee();

        send(get("/api/organizer/dashboard/summary"), attendee.token(), null).andExpect(status().isForbidden());
        statsRequest(attendee, eventId, null).andExpect(status().isForbidden());
        bookingsRequest(attendee, eventId).andExpect(status().isForbidden());
        send(get("/api/organizer/dashboard/summary"), null, null).andExpect(status().isUnauthorized());
        statsRequest(anonymous(), eventId, null).andExpect(status().isUnauthorized());
    }

    private ResultActions statsRequest(TestUser user, UUID eventId, Integer days)
            throws Exception {
        var request = get("/api/organizer/events/" + eventId + "/stats");
        if (days != null) {
            request.param("days", days.toString());
        }
        return send(request, user.token(), null);
    }

    private ResultActions bookingsRequest(TestUser user, UUID eventId) throws Exception {
        return send(get("/api/organizer/events/" + eventId + "/bookings"), user.token(), null);
    }
}
