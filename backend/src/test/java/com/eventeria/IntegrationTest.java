package com.eventeria;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16.16");

    static final Path UPLOADS_DIR;

    static {
        POSTGRES.start();
        try {
            UPLOADS_DIR = Files.createTempDirectory("eventeria-uploads");
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected JdbcTemplate jdbc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.uploads.dir", UPLOADS_DIR::toString);
    }

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE TABLE events, users CASCADE");
    }

    protected record TestUser(UUID id, String token) {}

    protected TestUser register(Role role) throws Exception {
        int n = SEQUENCE.incrementAndGet();
        Map<String, Object> body = Map.of(
                "name", "User " + n,
                "email", "user" + n + "@example.com",
                "password", "password123",
                "role", role.name());
        JsonNode response = read(send(post("/api/auth/register"), null, body).andExpect(status().isCreated()));
        return new TestUser(UUID.fromString(response.at("/user/id").asText()), response.get("token").asText());
    }

    protected Map<String, Object> eventBody(String title, String category, String location, Instant startsAt) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("description", "About " + title);
        body.put("category", category);
        body.put("location", location);
        body.put("startsAt", startsAt.toString());
        body.put("priceCents", 1500);
        body.put("capacity", 100);
        return body;
    }

    protected Map<String, Object> eventBody(String title) {
        return eventBody(title, "MUSIC", "Chennai", inDays(10));
    }

    protected UUID createEvent(TestUser organizer, Map<String, Object> body) throws Exception {
        JsonNode created = read(send(post("/api/events"), organizer.token(), body).andExpect(status().isCreated()));
        return UUID.fromString(created.get("id").asText());
    }

    protected UUID createPublishedEvent(TestUser organizer, Map<String, Object> body) throws Exception {
        UUID id = createEvent(organizer, body);
        send(post("/api/events/" + id + "/publish"), organizer.token(), null).andExpect(status().isOk());
        return id;
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    protected ResultActions putJson(String url, String token, Object body) throws Exception {
        return send(put(url), token, body);
    }

    protected JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    protected static Instant inDays(long days) {
        return Instant.now().plus(Duration.ofDays(days));
    }
}
