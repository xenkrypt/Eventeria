package com.eventeria.events.repository;

import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.entity.EventStatus;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class EventSpecifications {

    private static final char ESCAPE = '\\';

    private EventSpecifications() {}

    public static Specification<Event> hasStatus(EventStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Event> startsAfter(Instant instant) {
        return (root, query, cb) -> cb.greaterThan(root.get("startsAt"), instant);
    }

    public static Specification<Event> startsOnOrAfter(Instant instant) {
        return instant == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startsAt"), instant);
    }

    public static Specification<Event> startsBefore(Instant instant) {
        return instant == null ? null : (root, query, cb) -> cb.lessThan(root.get("startsAt"), instant);
    }

    public static Specification<Event> hasCategory(EventCategory category) {
        return category == null ? null : (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    public static Specification<Event> titleContains(String text) {
        return containsIgnoreCase("title", text);
    }

    public static Specification<Event> locationContains(String text) {
        return containsIgnoreCase("location", text);
    }

    private static Specification<Event> containsIgnoreCase(String attribute, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), pattern, ESCAPE);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
