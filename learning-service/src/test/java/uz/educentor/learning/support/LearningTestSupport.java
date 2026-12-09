package uz.educentor.learning.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Feeds the replicas with the same events academic-service and auth-service publish, and builds requests.
 */
public final class LearningTestSupport {

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final JwtTokenService tokens;
    private final IdempotentConsumer consumer;
    private final UserReplicaService users;
    private final GroupReplicaService groups;

    public LearningTestSupport(MockMvc mockMvc, ObjectMapper objectMapper, JwtTokenService tokens,
                               IdempotentConsumer consumer, UserReplicaService users, GroupReplicaService groups) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.tokens = tokens;
        this.consumer = consumer;
        this.users = users;
        this.groups = groups;
    }

    public UUID user(Role role) {
        UUID id = UUID.randomUUID();
        deliver(users::apply, UserReplicaService.USER_CREATED, id, Map.of("userId", id,
                "fullName", role.name().toLowerCase() + " " + id.toString().substring(0, 8), "role", role.name(),
                "active", true));
        return id;
    }

    /** A FIVE_SCALE group with weights ASSIGNMENT 40, EXAM 40, QUIZ 20. */
    public UUID group(UUID teacherId) {
        UUID id = UUID.randomUUID();
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("groupId", id);
        payload.put("courseId", UUID.randomUUID());
        payload.put("courseName", "English");
        payload.put("subjectId", UUID.randomUUID());
        payload.put("teacherId", teacherId);
        payload.put("name", "G-" + id.toString().substring(0, 4));
        payload.put("status", "ACTIVE");
        payload.put("gradingSchemeCode", "FIVE_SCALE");
        payload.put("gradingConfig", Map.of());
        payload.put("weights", Map.of("ASSIGNMENT", 40, "EXAM", 40, "QUIZ", 20));
        payload.put("monthlyPrice", 500000);
        deliver(groups::apply, GroupReplicaService.GROUP_CREATED, id, payload);
        return id;
    }

    public void enroll(UUID groupId, UUID studentId, String status) {
        UUID enrollmentId = UUID.nameUUIDFromBytes((groupId + "/" + studentId).getBytes());
        deliver(groups::apply, GroupReplicaService.ENROLLMENT_CREATED, enrollmentId, Map.of(
                "enrollmentId", enrollmentId, "groupId", groupId, "studentId", studentId, "status", status,
                "joinedAt", LocalDate.of(2026, 9, 1).toString(), "monthlyPrice", 500000));
    }

    public String bearer(UUID userId, Role role) {
        return bearer(userId, role, Set.of());
    }

    public String bearer(UUID userId, Role role, Set<UUID> children) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, children));
    }

    public MockHttpServletRequestBuilder postJson(String url, String bearer, Object body) throws Exception {
        return post(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    public MockHttpServletRequestBuilder putJson(String url, String bearer, Object body) throws Exception {
        return put(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    public JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    public UUID id(MvcResult result) throws Exception {
        return UUID.fromString(data(result).get("id").asText());
    }

    public Map<String, Object> assignment(String type, Instant deadline) {
        return Map.of("title", type + " task", "description", "Do it", "type", type,
                "deadline", deadline.toString(), "maxScore", 20);
    }

    private void deliver(java.util.function.Consumer<EventEnvelope> handler, String type, UUID aggregateId,
                         Map<String, Object> payload) {
        consumer.process(new EventEnvelope(UUID.randomUUID(), type, 1, Instant.now(), "test", aggregateId,
                objectMapper.valueToTree(payload)), handler);
    }

    public MockMvc mockMvc() {
        return mockMvc;
    }
}
