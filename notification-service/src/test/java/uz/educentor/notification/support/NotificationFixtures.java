package uz.educentor.notification.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.notification.messaging.NotificationEventRouter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Builds the events other services publish and hands them to the router the way the internal event endpoint does.
 */
public class NotificationFixtures {

    private final ObjectMapper objectMapper;
    private final JwtTokenService tokens;
    private final IdempotentConsumer consumer;
    private final UserReplicaService users;
    private final GroupReplicaService groups;
    private final NotificationEventRouter router;

    public NotificationFixtures(ObjectMapper objectMapper, JwtTokenService tokens, IdempotentConsumer consumer,
                                UserReplicaService users, GroupReplicaService groups, NotificationEventRouter router) {
        this.objectMapper = objectMapper;
        this.tokens = tokens;
        this.consumer = consumer;
        this.users = users;
        this.groups = groups;
        this.router = router;
    }

    public UUID user(Role role) {
        return user(role, null);
    }

    public UUID user(Role role, String email) {
        UUID id = UUID.randomUUID();
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", id);
        payload.put("fullName", "Ali " + id.toString().substring(0, 4));
        payload.put("email", email);
        payload.put("role", role.name());
        payload.put("active", true);
        deliver(users::apply, envelope(UserReplicaService.USER_CREATED, id, payload));
        return id;
    }

    public void link(UUID parentId, UUID studentId) {
        deliver(users::apply, envelope("parent.linked", parentId, Map.of("parentId", parentId,
                "studentId", studentId)));
    }

    public UUID group(UUID teacherId) {
        UUID id = UUID.randomUUID();
        Map<String, Object> payload = new HashMap<>();
        payload.put("groupId", id);
        payload.put("courseId", UUID.randomUUID());
        payload.put("courseName", "English");
        payload.put("subjectId", UUID.randomUUID());
        payload.put("teacherId", teacherId);
        payload.put("name", "IELTS-1");
        payload.put("status", "ACTIVE");
        payload.put("gradingSchemeCode", "POINTS_100");
        payload.put("gradingConfig", Map.of());
        payload.put("weights", Map.of("ASSIGNMENT", 50, "EXAM", 50));
        payload.put("monthlyPrice", 500000);
        deliver(groups::apply, envelope(GroupReplicaService.GROUP_CREATED, id, payload));
        return id;
    }

    public void enroll(UUID groupId, UUID studentId) {
        UUID enrollmentId = UUID.nameUUIDFromBytes((groupId + "/" + studentId).getBytes());
        deliver(groups::apply, envelope(GroupReplicaService.ENROLLMENT_CREATED, enrollmentId, Map.of(
                "enrollmentId", enrollmentId, "groupId", groupId, "studentId", studentId, "status", "ACTIVE",
                "joinedAt", "2026-09-01", "monthlyPrice", 500000)));
    }

    public EventEnvelope attendance(UUID groupId, UUID studentId, String status, String previousStatus) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("attendanceId", UUID.randomUUID());
        payload.put("lessonId", UUID.randomUUID());
        payload.put("groupId", groupId);
        payload.put("studentId", studentId);
        payload.put("lessonDate", LocalDate.of(2026, 10, 12).toString());
        payload.put("status", status);
        payload.put("previousStatus", previousStatus);
        return envelope("attendance.marked", studentId, payload);
    }

    public EventEnvelope assignmentCreated(UUID groupId) {
        UUID id = UUID.randomUUID();
        return envelope("assignment.created", id, Map.of("assignmentId", id, "groupId", groupId,
                "title", "Essay", "type", "TEXT", "component", "ASSIGNMENT",
                "deadline", "2026-10-15T14:00:00Z", "maxScore", 20));
    }

    public EventEnvelope paymentReceived(UUID studentId, String amount) {
        UUID id = UUID.randomUUID();
        return envelope("payment.received", id, Map.of("paymentId", id, "studentId", studentId,
                "amount", new BigDecimal(amount), "paidAt", "2026-10-12T05:00:00Z"));
    }

    public EventEnvelope paymentStatus(UUID groupId, UUID studentId, String status, String previousStatus) {
        UUID chargeId = UUID.randomUUID();
        Map<String, Object> payload = new HashMap<>();
        payload.put("chargeId", chargeId);
        payload.put("studentId", studentId);
        payload.put("groupId", groupId);
        payload.put("period", "2026-10");
        payload.put("status", status);
        payload.put("previousStatus", previousStatus);
        payload.put("amount", new BigDecimal("500000.00"));
        payload.put("debt", new BigDecimal("500000.00"));
        payload.put("overdueDays", 3);
        payload.put("dueDate", "2026-10-10");
        return envelope("payment-status.changed", chargeId, payload);
    }

    public EventEnvelope riskChanged(UUID groupId, UUID studentId, String level) {
        return envelope("risk.level-changed", studentId, Map.of("studentId", studentId, "groupId", groupId,
                "level", level, "previousLevel", "YELLOW", "score", 75,
                "reasons", List.of(Map.of("code", "CONSECUTIVE_ABSENCES", "points", 40, "detail", "3"))));
    }

    /** Delivers through the idempotent consumer; returns whether it was processed (false = duplicate). */
    public boolean deliver(EventEnvelope envelope) {
        return consumer.process(envelope, router::route);
    }

    public String bearer(UUID userId, Role role) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, Set.of()));
    }

    public String telegramUpdate(long chatId, String text) throws JsonProcessingException {
        return objectMapper.writeValueAsString(Map.of("update_id", 1, "message",
                Map.of("chat", Map.of("id", chatId), "text", text)));
    }

    public EventEnvelope envelope(String type, UUID aggregateId, Map<String, Object> payload) {
        return new EventEnvelope(UUID.randomUUID(), type, 1, Instant.now(), "test", aggregateId,
                objectMapper.valueToTree(payload));
    }

    private void deliver(Consumer<EventEnvelope> target, EventEnvelope envelope) {
        consumer.process(envelope, target);
    }
}
