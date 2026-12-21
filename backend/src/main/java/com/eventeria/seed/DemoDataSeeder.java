package com.eventeria.seed;

import com.eventeria.auth.dto.RegisterRequest;
import com.eventeria.auth.entity.Role;
import com.eventeria.auth.entity.User;
import com.eventeria.auth.repository.UserRepository;
import com.eventeria.auth.service.AuthService;
import com.eventeria.bookings.service.BookingService;
import com.eventeria.events.dto.EventRequest;
import com.eventeria.events.dto.EventResponse;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.service.EventService;
import com.eventeria.inventory.service.ReservationService;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Fills an empty database with demo data through the real services, so every read model stays consistent. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    static final String PASSWORD = "demo12345";
    private static final int CANCEL_EVERY = 5;

    private record Account(String name, String email, Role role) {}

    private record Show(
            int organizer,
            String title,
            EventCategory category,
            String location,
            int daysAhead,
            int priceCents,
            int capacity,
            int buyers,
            boolean published) {}

    private static final List<Account> ORGANIZERS = List.of(
            new Account("Olivia Organizer", "olivia@demo.eventeria", Role.ORGANIZER),
            new Account("Omar Organizer", "omar@demo.eventeria", Role.ORGANIZER));

    private static final List<Account> ATTENDEES = List.of(
            new Account("Asha Attendee", "asha@demo.eventeria", Role.ATTENDEE),
            new Account("Arjun Attendee", "arjun@demo.eventeria", Role.ATTENDEE),
            new Account("Aisha Attendee", "aisha@demo.eventeria", Role.ATTENDEE),
            new Account("Ayaan Attendee", "ayaan@demo.eventeria", Role.ATTENDEE),
            new Account("Anika Attendee", "anika@demo.eventeria", Role.ATTENDEE));

    private static final int SOLD_OUT = -1;

    private static final List<Show> SHOWS = List.of(
            new Show(0, "Monsoon Rock Night", EventCategory.MUSIC, "Chennai", 6, 45000, 300, 5, true),
            new Show(0, "Indie Acoustic Evenings", EventCategory.MUSIC, "Bengaluru", 14, 30000, 120, 3, true),
            new Show(1, "Cloud Native Summit", EventCategory.TECH, "Bengaluru", 20, 120000, 400, 4, true),
            new Show(1, "Hack the Campus", EventCategory.COLLEGE_FEST, "Pune", 9, 0, 250, 5, true),
            new Show(0, "Spring Fest Cultural Night", EventCategory.COLLEGE_FEST, "Hyderabad", 33, 15000, 500, 2, true),
            new Show(1, "Pottery and Clay Workshop", EventCategory.WORKSHOP, "Kochi", 12, 80000, 25, 4, true),
            new Show(0, "Product Design Masterclass", EventCategory.WORKSHOP, "Mumbai", 41, 250000, 40, 1, true),
            new Show(1, "Future of Fintech Conference", EventCategory.CONFERENCE, "Mumbai", 27, 350000, 600, 3, true),
            new Show(0, "City Marathon 10K", EventCategory.SPORTS, "Delhi", 48, 50000, 1000, 5, true),
            new Show(1, "Food Truck Carnival", EventCategory.OTHER, "Goa", 18, 10000, 800, 2, true),
            new Show(1, "Midnight Jazz Club", EventCategory.MUSIC, "Kolkata", 5, 60000, SOLD_OUT, 5, true),
            new Show(0, "Open Mic Contest", EventCategory.OTHER, "Chennai", 55, 5000, 80, 0, false),
            new Show(1, "AI Builders Meetup", EventCategory.TECH, "Hyderabad", 62, 20000, 150, 0, false));

    private final AuthService auth;
    private final UserRepository users;
    private final EventService events;
    private final ReservationService reservations;
    private final BookingService bookings;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        List<UUID> organizerIds = ORGANIZERS.stream().map(this::ensureUser).toList();
        List<UUID> attendeeIds = ATTENDEES.stream().map(this::ensureUser).toList();

        int created = 0;
        int bookingCount = 0;
        for (int index = 0; index < SHOWS.size(); index++) {
            Show show = SHOWS.get(index);
            UUID organizerId = organizerIds.get(show.organizer());
            if (hasEvent(organizerId, show.title())) {
                continue;
            }
            int[] quantities = quantities(index, show.buyers());
            int capacity = show.capacity() == SOLD_OUT ? Arrays.stream(quantities).sum() : show.capacity();
            EventResponse event = events.create(organizerId, request(show, capacity));
            created++;
            if (show.published()) {
                events.publish(organizerId, event.id());
                bookingCount += book(event, attendeeIds, quantities, bookingCount, show.capacity() != SOLD_OUT);
            }
        }
        log.info("Demo seed finished: {} new events, {} new bookings", created, bookingCount);
    }

    private int book(EventResponse event, List<UUID> attendeeIds, int[] quantities, int bookingsSoFar, boolean mayCancel) {
        int made = 0;
        for (int buyer = 0; buyer < quantities.length; buyer++) {
            UUID attendee = attendeeIds.get(buyer);
            String key = "seed-" + event.id() + "-" + buyer;
            UUID reservationId = reservations.reserve(attendee, event.id(), quantities[buyer], key).reservation().id();
            UUID bookingId = bookings.confirm(attendee, reservationId).booking().id();
            made++;
            if (mayCancel && (bookingsSoFar + made) % CANCEL_EVERY == 0) {
                bookings.cancel(attendee, bookingId);
            }
        }
        return made;
    }

    private UUID ensureUser(Account account) {
        return users.findByEmail(account.email())
                .map(User::getId)
                .orElseGet(() -> auth.register(new RegisterRequest(account.name(), account.email(), PASSWORD, account.role()))
                        .user()
                        .id());
    }

    private boolean hasEvent(UUID organizerId, String title) {
        return events.listOwn(organizerId).stream().anyMatch(event -> event.title().equals(title));
    }

    private EventRequest request(Show show, int capacity) {
        Instant startsAt = clock.instant().plus(show.daysAhead(), ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        return new EventRequest(
                show.title(),
                "Join us for " + show.title() + " in " + show.location() + ". Doors open an hour before the start.",
                show.category(),
                show.location(),
                startsAt,
                null,
                show.priceCents(),
                capacity);
    }

    private static int[] quantities(int showIndex, int buyers) {
        int[] quantities = new int[buyers];
        for (int buyer = 0; buyer < buyers; buyer++) {
            quantities[buyer] = 1 + (buyer + showIndex) % 3;
        }
        return quantities;
    }

}
