package uz.educentor.billing.support;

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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Billing integration tests run on a movable clock. "Today" starts at 2026-09-05 12:00 in Tashkent.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
@Import(BillingIntegrationTest.ClockConfig.class)
@TestPropertySource(properties = "educentor.billing.schedulers-enabled=false")
public abstract class BillingIntegrationTest {

    protected static final ZoneId TASHKENT = ZoneId.of("Asia/Tashkent");
    protected static final String PRICE = "600000.00";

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

    protected String admin;

    @BeforeEach
    void resetClock() {
        setToday(LocalDate.of(2026, 9, 5));
    }

    /** Moves the clock; tokens are checked against it, so the admin token is issued again. */
    protected void setToday(LocalDate date) {
        clock.set(LocalDateTime.of(date, java.time.LocalTime.NOON).atZone(TASHKENT).toInstant());
        admin = bearer(UUID.randomUUID(), Role.ADMIN);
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
        payload.put("courseName", "Math");
        payload.put("subjectId", UUID.randomUUID());
        payload.put("teacherId", teacherId);
        payload.put("name", "G-" + id.toString().substring(0, 4));
        payload.put("status", "ACTIVE");
        payload.put("gradingSchemeCode", "POINTS_100");
        payload.put("gradingConfig", Map.of());
        payload.put("weights", Map.of("ASSIGNMENT", 50, "EXAM", 50));
        payload.put("monthlyPrice", PRICE);
        deliver(groups::apply, GroupReplicaService.GROUP_CREATED, id, payload);
        return id;
    }

    /** Sends an enrollment event the way academic-service does; returns the enrollment id. */
    protected UUID enroll(UUID groupId, UUID studentId, String status, LocalDate joinedAt) {
        UUID enrollmentId = UUID.nameUUIDFromBytes((groupId + "/" + studentId).getBytes());
        Map<String, Object> payload = new HashMap<>();
        payload.put("enrollmentId", enrollmentId);
        payload.put("groupId", groupId);
        payload.put("studentId", studentId);
        payload.put("status", status);
        payload.put("joinedAt", joinedAt.toString());
        payload.put("monthlyPrice", PRICE);
        deliver(groups::apply, GroupReplicaService.ENROLLMENT_STATUS_CHANGED, enrollmentId, payload);
        return enrollmentId;
    }

    protected String bearer(UUID userId, Role role) {
        return bearer(userId, role, Set.of());
    }

    protected String bearer(UUID userId, Role role, Set<UUID> children) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, children));
    }

    protected MockHttpServletRequestBuilder pay(String key, UUID studentId, String amount) throws Exception {
        return pay(admin, key, studentId, amount);
    }

    protected MockHttpServletRequestBuilder pay(String bearer, String key, UUID studentId, String amount)
            throws Exception {
        MockHttpServletRequestBuilder request = post("/api/v1/payments").header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("studentId", studentId, "amount", amount,
                        "method", "CASH")));
        return key == null ? request : request.header("Idempotency-Key", key);
    }

    protected JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    private void deliver(Consumer<EventEnvelope> handler, String type, UUID aggregateId, Map<String, Object> payload) {
        consumer.process(new EventEnvelope(UUID.randomUUID(), type, 1, Instant.now(), "test", aggregateId,
                objectMapper.valueToTree(payload)), handler);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {

        @Bean
        MutableClock clock() {
            return new MutableClock(Instant.parse("2026-09-05T07:00:00Z"));
        }
    }
}
