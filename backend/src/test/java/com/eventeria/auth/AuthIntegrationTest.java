package com.eventeria.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthIntegrationTest extends IntegrationTest {

    private static Map<String, Object> registration(String email) {
        return Map.of("name", "Asha", "email", email, "password", "password123", "role", "ORGANIZER");
    }

    @Test
    void registerReturnsTokenAndUserAndStoresHashedPassword() throws Exception {
        send(post("/api/auth/register"), null, registration("Asha@Example.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("asha@example.com"))
                .andExpect(jsonPath("$.user.role").value("ORGANIZER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        String stored = jdbc.queryForObject("SELECT password_hash FROM users", String.class);
        assertThat(stored).startsWith("$2").isNotEqualTo("password123");
    }

    @Test
    void registerRejectsDuplicateEmailCaseInsensitively() throws Exception {
        send(post("/api/auth/register"), null, registration("asha@example.com")).andExpect(status().isCreated());

        send(post("/api/auth/register"), null, registration("ASHA@example.com"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email is already registered"))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    void registerReturnsFieldErrorsForInvalidInput() throws Exception {
        Map<String, Object> body = Map.of("name", "", "email", "not-an-email", "password", "short", "role", "ATTENDEE");

        send(post("/api/auth/register"), null, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasKey("name")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("email")))
                .andExpect(jsonPath("$.fieldErrors", hasKey("password")));
    }

    @Test
    void loginReturnsTokenForValidCredentials() throws Exception {
        send(post("/api/auth/register"), null, registration("asha@example.com")).andExpect(status().isCreated());

        send(post("/api/auth/login"), null, Map.of("email", "asha@example.com", "password", "password123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("Asha"));
    }

    @Test
    void loginRejectsWrongPasswordAndUnknownEmailWithTheSameError() throws Exception {
        send(post("/api/auth/register"), null, registration("asha@example.com")).andExpect(status().isCreated());

        send(post("/api/auth/login"), null, Map.of("email", "asha@example.com", "password", "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
        send(post("/api/auth/login"), null, Map.of("email", "nobody@example.com", "password", "password123"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void meReturnsCurrentUserForValidToken() throws Exception {
        TestUser user = register(Role.ATTENDEE);

        send(get("/api/auth/me"), user.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.id().toString()))
                .andExpect(jsonPath("$.role").value("ATTENDEE"));
    }

    @Test
    void meReturnsJsonUnauthorizedWithoutOrWithInvalidToken() throws Exception {
        send(get("/api/auth/me"), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/auth/me"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        send(get("/api/auth/me"), "not.a.token", null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
