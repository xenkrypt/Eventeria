package com.eventeria;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.auth.entity.Role;
import com.eventeria.common.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.TestClockConfig.class)
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16.16");

    protected static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

    static final Path UPLOADS_DIR;

    static {
        POSTGRES.start();
        KAFKA.start();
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

    @Autowired
    protected TestClock clock;

    @Autowired
    private JwtService jwtService;

    @TestConfiguration
    static class TestClockConfig {

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.uploads.dir", UPLOADS_DIR::toString);
        registry.add("app.reservations.expiry-interval", () -> "1h");
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("app.kafka.retry-interval", () -> "100ms");
        registry.add("app.kafka.max-retries", () -> "2");
        registry.add("app.outbox.send-timeout", () -> "3s");
        registry.add("app.analytics.time-zone", () -> "Asia/Kolkata");
        registry.add("spring.kafka.producer.properties.max.block.ms", () -> "2000");
        registry.add("spring.kafka.producer.properties.request.timeout.ms", () -> "2000");
        registry.add("spring.kafka.producer.properties.delivery.timeout.ms", () -> "6000");
    }

    @BeforeEach
    void cleanDatabase() {
        clock.reset();
        truncateTables();
    }

    // The outbox publisher and the Kafka consumer keep running in the background and can deadlock with TRUNCATE.
    private void truncateTables() {
        for (int attempt = 1; ; attempt++) {
            try {
                jdbc.execute("TRUNCATE TABLE events, users, outbox_events, processed_events CASCADE");
                return;
            } catch (PessimisticLockingFailureException ex) {
                if (attempt == 5) {
                    throw ex;
                }
            }
        }
    }

    protected record TestUser(UUID id, String token) {}

    protected TestUser anonymous() {
        return new TestUser(UUID.randomUUID(), null);
    }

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

    protected List<TestUser> insertAttendees(int count) {
        int start = SEQUENCE.getAndAdd(count);
        List<TestUser> attendees = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            UUID id = UUID.randomUUID();
            String email = "bulk" + (start + i) + "@example.com";
            jdbc.update("INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, 'unused', 'ATTENDEE')",
                    id, "Bulk " + (start + i), email);
            attendees.add(new TestUser(id, jwtService.generateToken(id, email, Role.ATTENDEE)));
        }
        return attendees;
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
