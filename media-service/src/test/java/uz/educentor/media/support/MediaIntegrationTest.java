package uz.educentor.media.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Base for media-service integration tests: PostgreSQL and Redis containers, in-memory file storage, a movable
 * clock (starts 2026-10-01 10:00 Tashkent) and the minute flush off, so tests call it themselves.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
@Import({RedisTestcontainersConfiguration.class, MediaIntegrationTest.ClockConfig.class})
@TestPropertySource(properties = "educentor.media.progress-flush-enabled=false")
public abstract class MediaIntegrationTest {

    protected static final Instant START = Instant.parse("2026-10-01T05:00:00Z");

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected MutableClock clock;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private IdempotentConsumer consumer;
    @Autowired
    private UserReplicaService users;
    @Autowired
    private GroupReplicaService groups;

    @BeforeEach
    void resetClock() {
        clock.set(START);
    }

    protected UUID user(Role role) {
        UUID id = UUID.randomUUID();
        deliver(users::apply, UserReplicaService.USER_CREATED, id, Map.of("userId", id,
                "fullName", role.name().toLowerCase() + " " + id.toString().substring(0, 8), "role", role.name(),
                "active", true));
        return id;
    }

    protected UUID group(UUID teacherId) {
        UUID id = UUID.randomUUID();
        Map<String, Object> payload = new HashMap<>();
        payload.put("groupId", id);
        payload.put("courseId", UUID.randomUUID());
        payload.put("courseName", "IT");
        payload.put("subjectId", UUID.randomUUID());
        payload.put("teacherId", teacherId);
        payload.put("name", "G-" + id.toString().substring(0, 4));
        payload.put("status", "ACTIVE");
        payload.put("gradingSchemeCode", "POINTS_100");
        payload.put("gradingConfig", Map.of());
        payload.put("weights", Map.of("ASSIGNMENT", 50, "EXAM", 50));
        payload.put("monthlyPrice", 500000);
        deliver(groups::apply, GroupReplicaService.GROUP_CREATED, id, payload);
        return id;
    }

    protected void enroll(UUID groupId, UUID studentId, String status) {
        UUID enrollmentId = UUID.nameUUIDFromBytes((groupId + "/" + studentId).getBytes());
        deliver(groups::apply, GroupReplicaService.ENROLLMENT_STATUS_CHANGED, enrollmentId, Map.of(
                "enrollmentId", enrollmentId, "groupId", groupId, "studentId", studentId, "status", status,
                "joinedAt", LocalDate.of(2026, 9, 1).toString(), "monthlyPrice", 500000));
    }

    /** Token issued against the current test clock. */
    protected String bearer(UUID userId, Role role) {
        return bearer(userId, role, Set.of());
    }

    protected String bearer(UUID userId, Role role, Set<UUID> children) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, children));
    }

    protected MockHttpServletRequestBuilder upload(String url, String bearer, MockMultipartFile file,
                                                   Map<String, String> params) {
        var request = multipart(url).file(file);
        params.forEach(request::param);
        return request.header(HttpHeaders.AUTHORIZATION, bearer);
    }

    protected MockHttpServletRequestBuilder postJson(String url, String bearer, Object body) throws Exception {
        return post(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    protected MockHttpServletRequestBuilder putJson(String url, String bearer, Object body) throws Exception {
        return put(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    protected JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    protected UUID id(MvcResult result) throws Exception {
        return UUID.fromString(data(result).get("id").asText());
    }

    private void deliver(Consumer<EventEnvelope> handler, String type, UUID aggregateId, Map<String, Object> payload) {
        consumer.process(new EventEnvelope(UUID.randomUUID(), type, 1, Instant.now(), "test", aggregateId,
                objectMapper.valueToTree(payload)), handler);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {

        @Bean
        MutableClock clock() {
            return new MutableClock(START);
        }
    }
}
