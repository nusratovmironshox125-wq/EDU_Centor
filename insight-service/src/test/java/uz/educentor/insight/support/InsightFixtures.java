package uz.educentor.insight.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.insight.messaging.InsightEventHandler;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Builds the events other services publish and hands them to the handlers the way the internal event endpoint does.
 */
public class InsightFixtures {

    private final ObjectMapper objectMapper;
    private final JwtTokenService tokens;
    private final IdempotentConsumer consumer;
    private final UserReplicaService users;
    private final GroupReplicaService groups;
    private final InsightEventHandler handler;

    public InsightFixtures(ObjectMapper objectMapper, JwtTokenService tokens, IdempotentConsumer consumer,
                           UserReplicaService users, GroupReplicaService groups, InsightEventHandler handler) {
        this.objectMapper = objectMapper;
        this.tokens = tokens;
        this.consumer = consumer;
        this.users = users;
        this.groups = groups;
        this.handler = handler;
    }

    public UUID user(Role role) {
        UUID id = UUID.randomUUID();
        deliver(users::apply, envelope(UserReplicaService.USER_CREATED, id, Map.of("userId", id,
                "fullName", role.name().toLowerCase() + " " + id.toString().substring(0, 8), "role", role.name(),
                "active", true)));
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
        payload.put("name", "G-" + id.toString().substring(0, 4));
        payload.put("status", "ACTIVE");
        payload.put("gradingSchemeCode", "POINTS_100");
        payload.put("gradingConfig", Map.of());
        payload.put("weights", Map.of("ASSIGNMENT", 50, "EXAM", 50));
        payload.put("monthlyPrice", 500000);
        deliver(groups::apply, envelope(GroupReplicaService.GROUP_CREATED, id, payload));
        return id;
    }

    public void enroll(UUID groupId, UUID studentId, LocalDate joinedAt) {
        UUID enrollmentId = UUID.nameUUIDFromBytes((groupId + "/" + studentId).getBytes());
        deliver(groups::apply, envelope(GroupReplicaService.ENROLLMENT_CREATED, enrollmentId, Map.of(
                "enrollmentId", enrollmentId, "groupId", groupId, "studentId", studentId, "status", "ACTIVE",
                "joinedAt", joinedAt.toString(), "monthlyPrice", 500000)));
    }

    public EventEnvelope attendance(UUID groupId, UUID studentId, LocalDate lessonDate, String status,
                                    Instant at) {
        UUID lessonId = UUID.nameUUIDFromBytes((groupId + "/" + lessonDate).getBytes());
        UUID attendanceId = UUID.nameUUIDFromBytes((lessonId + "/" + studentId).getBytes());
        return envelope(InsightEventHandler.ATTENDANCE_MARKED, attendanceId, at, Map.of("attendanceId", attendanceId,
                "lessonId", lessonId, "groupId", groupId, "studentId", studentId, "lessonDate",
                lessonDate.toString(), "status", status));
    }

    public EventEnvelope grade(UUID groupId, UUID studentId, UUID gradeId, String sourceType, UUID sourceId,
                               int percent, Instant at) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("gradeId", gradeId);
        payload.put("studentId", studentId);
        payload.put("groupId", groupId);
        payload.put("component", "ASSIGNMENT");
        payload.put("sourceType", sourceType);
        payload.put("sourceId", sourceId);
        payload.put("title", "Task");
        payload.put("valuePercent", percent);
        return envelope(InsightEventHandler.GRADE_ASSIGNED, gradeId, at, payload);
    }

    public EventEnvelope assignment(UUID groupId, UUID assignmentId, Instant deadline) {
        return envelope(InsightEventHandler.ASSIGNMENT_CREATED, assignmentId, Instant.now(), Map.of(
                "assignmentId", assignmentId, "groupId", groupId, "title", "Essay", "type", "TEXT",
                "component", "ASSIGNMENT", "deadline", deadline.toString(), "maxScore", 20));
    }

    public EventEnvelope submission(UUID groupId, UUID assignmentId, UUID studentId, Instant at) {
        UUID id = UUID.randomUUID();
        return envelope(InsightEventHandler.SUBMISSION_CREATED, id, at, Map.of("submissionId", id,
                "assignmentId", assignmentId, "groupId", groupId, "studentId", studentId, "version", 1,
                "submittedAt", at.toString(), "late", false));
    }

    public EventEnvelope paymentStatus(UUID groupId, UUID studentId, String period, String status, String debt,
                                       int overdueDays, Instant at) {
        UUID chargeId = UUID.nameUUIDFromBytes((groupId + "/" + studentId + "/" + period).getBytes());
        return envelope(InsightEventHandler.PAYMENT_STATUS_CHANGED, chargeId, at, Map.ofEntries(
                Map.entry("chargeId", chargeId), Map.entry("studentId", studentId), Map.entry("groupId", groupId),
                Map.entry("enrollmentId", UUID.randomUUID()), Map.entry("period", period),
                Map.entry("status", status), Map.entry("amount", new BigDecimal("500000.00")),
                Map.entry("debt", new BigDecimal(debt)), Map.entry("overdueDays", overdueDays),
                Map.entry("dueDate", period + "-10")));
    }

    public EventEnvelope videoWatched(UUID groupId, UUID studentId, UUID videoId, Instant at) {
        return envelope(InsightEventHandler.VIDEO_WATCHED, UUID.randomUUID(), at, Map.of("videoId", videoId,
                "groupId", groupId, "studentId", studentId, "watchedAt", at.toString(), "positionSec", 30,
                "maxWatchedPercent", 10));
    }

    public EventEnvelope videoCompleted(UUID groupId, UUID studentId, UUID videoId, Instant at) {
        return envelope(InsightEventHandler.VIDEO_COMPLETED, UUID.randomUUID(), at, Map.of("videoId", videoId,
                "groupId", groupId, "studentId", studentId, "completedAt", at.toString()));
    }

    /** Delivers through the idempotent consumer; returns whether it was processed (false = duplicate). */
    public boolean deliver(EventEnvelope envelope) {
        return consumer.process(envelope, handler::handle);
    }

    public String bearer(UUID userId, Role role) {
        return bearer(userId, role, Set.of());
    }

    public String bearer(UUID userId, Role role, Set<UUID> children) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, children));
    }

    public EventEnvelope envelope(String type, UUID aggregateId, Instant at, Map<String, Object> payload) {
        return new EventEnvelope(UUID.randomUUID(), type, 1, at, "test", aggregateId,
                objectMapper.valueToTree(payload));
    }

    private EventEnvelope envelope(String type, UUID aggregateId, Map<String, Object> payload) {
        return envelope(type, aggregateId, Instant.now(), payload);
    }

    private void deliver(Consumer<EventEnvelope> target, EventEnvelope envelope) {
        consumer.process(envelope, target);
    }
}
