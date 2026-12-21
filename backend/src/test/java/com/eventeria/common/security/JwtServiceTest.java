package com.eventeria.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventeria.auth.entity.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private static final Instant NOW = Instant.parse("2030-01-01T10:00:00Z");

    private final UUID userId = UUID.randomUUID();

    private JwtService serviceAt(Instant instant, String secret) {
        return new JwtService(new JwtProperties(secret, 60), Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    void roundTripsUserIdentityAndRole() {
        String token = serviceAt(NOW, SECRET).generateToken(userId, "asha@example.com", Role.ORGANIZER);

        var user = serviceAt(NOW.plus(Duration.ofMinutes(30)), SECRET).parse(token);

        assertThat(user).contains(new AuthenticatedUser(userId, "asha@example.com", Role.ORGANIZER));
    }

    @Test
    void rejectsExpiredToken() {
        String token = serviceAt(NOW, SECRET).generateToken(userId, "asha@example.com", Role.ATTENDEE);

        assertThat(serviceAt(NOW.plus(Duration.ofMinutes(61)), SECRET).parse(token)).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = serviceAt(NOW, "another-secret-another-secret-123456")
                .generateToken(userId, "asha@example.com", Role.ATTENDEE);

        assertThat(serviceAt(NOW, SECRET).parse(token)).isEmpty();
    }

    @Test
    void rejectsMalformedToken() {
        assertThat(serviceAt(NOW, SECRET).parse("not.a.jwt")).isEmpty();
        assertThat(serviceAt(NOW, SECRET).parse("")).isEmpty();
    }
}
