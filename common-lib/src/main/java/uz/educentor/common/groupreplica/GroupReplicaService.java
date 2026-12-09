package uz.educentor.common.groupreplica;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Applies {@code edu.group} and {@code edu.enrollment} events to {@code group_refs} / {@code group_students}.
 */
@RequiredArgsConstructor
public class GroupReplicaService implements GroupDirectory {

    public static final String GROUP_CREATED = "group.created";
    public static final String GROUP_UPDATED = "group.updated";
    public static final String ENROLLMENT_CREATED = "enrollment.created";
    public static final String ENROLLMENT_STATUS_CHANGED = "enrollment.status-changed";

    private final GroupRefRepository groups;
    private final GroupStudentRepository students;
    private final EventEnvelopeReader reader;
    private final Clock clock;
    private final ApplicationEventPublisher applicationEvents;

    @Transactional
    public void apply(EventEnvelope envelope) {
        switch (envelope.eventType()) {
            case GROUP_CREATED, GROUP_UPDATED -> upsertGroup(reader.payload(envelope, GroupPayload.class));
            case ENROLLMENT_CREATED, ENROLLMENT_STATUS_CHANGED ->
                    upsertStudent(reader.payload(envelope, EnrollmentPayload.class));
            default -> {
                // not part of the replica
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GroupRef> findGroup(UUID groupId) {
        return groups.findById(groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupRef requireGroup(UUID groupId) {
        return groups.findById(groupId).orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveStudent(UUID groupId, UUID studentId) {
        return students.findById(new GroupStudentId(groupId, studentId)).map(GroupStudent::isActive).orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isMember(UUID groupId, UUID studentId) {
        return students.existsById(new GroupStudentId(groupId, studentId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> activeStudentIds(UUID groupId) {
        return students.findStudentIds(groupId, GroupStudent.ACTIVE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> groupIdsOfStudent(UUID studentId) {
        return students.findGroupIds(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isStudentOfTeacher(UUID studentId, UUID teacherId) {
        return students.isStudentOfTeacher(studentId, teacherId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupRef> allGroups() {
        return groups.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupStudent> enrollmentsWithStatus(String status) {
        return students.findByStatus(status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupStudent> enrollmentsOfGroup(UUID groupId) {
        return students.findByIdGroupId(groupId);
    }

    private void upsertGroup(GroupPayload payload) {
        GroupRef group = groups.findById(payload.groupId()).orElseGet(() -> new GroupRef(payload.groupId()));
        group.setCourseId(payload.courseId());
        group.setCourseName(payload.courseName());
        group.setTeacherId(payload.teacherId());
        group.setName(payload.name());
        group.setStatus(payload.status());
        group.setSchemeCode(payload.gradingSchemeCode());
        group.setSchemeConfig(payload.gradingConfig());
        group.setWeights(payload.weights() == null ? new HashMap<>() : new HashMap<>(payload.weights()));
        group.setMonthlyPrice(payload.monthlyPrice());
        group.setUpdatedAt(Instant.now(clock));
        groups.save(group);
    }

    private void upsertStudent(EnrollmentPayload payload) {
        GroupStudentId id = new GroupStudentId(payload.groupId(), payload.studentId());
        GroupStudent student = students.findById(id).orElseGet(() -> new GroupStudent(id));
        String previousStatus = student.getStatus();
        student.setEnrollmentId(payload.enrollmentId());
        student.setStatus(payload.status());
        student.setJoinedAt(payload.joinedAt());
        student.setLeftAt(payload.leftAt());
        student.setMonthlyPrice(payload.monthlyPrice());
        student.setUpdatedAt(Instant.now(clock));
        applicationEvents.publishEvent(new EnrollmentReplicaChanged(students.save(student), previousStatus));
    }

    public record GroupPayload(UUID groupId, UUID courseId, String courseName, UUID subjectId, UUID teacherId,
                               String name, String status, String gradingSchemeCode, JsonNode gradingConfig,
                               Map<String, BigDecimal> weights, BigDecimal monthlyPrice) {
    }

    public record EnrollmentPayload(UUID enrollmentId, UUID groupId, UUID studentId, String status,
                                    String previousStatus, LocalDate joinedAt, LocalDate leftAt,
                                    BigDecimal monthlyPrice) {
    }
}
