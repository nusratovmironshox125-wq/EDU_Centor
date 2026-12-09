package uz.educentor.academic.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.academic.attendance.entity.Attendance;
import uz.educentor.academic.attendance.entity.AttendanceStatus;
import uz.educentor.academic.course.entity.Course;
import uz.educentor.academic.course.entity.GradeComponent;
import uz.educentor.academic.enrollment.entity.Enrollment;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.academic.lesson.entity.Lesson;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Translates academic changes into {@code edu.group}, {@code edu.enrollment} and {@code edu.attendance} events
 * (see docs/events.md). Events about a student are keyed by {@code studentId} to keep per-student ordering.
 */
@Component
@RequiredArgsConstructor
public class AcademicEventPublisher {

    public static final String GROUP_CREATED = "group.created";
    public static final String GROUP_UPDATED = "group.updated";
    public static final String ENROLLMENT_CREATED = "enrollment.created";
    public static final String ENROLLMENT_STATUS_CHANGED = "enrollment.status-changed";
    public static final String ATTENDANCE_MARKED = "attendance.marked";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void groupCreated(Group group) {
        publishGroup(GROUP_CREATED, group);
    }

    public void groupUpdated(Group group) {
        publishGroup(GROUP_UPDATED, group);
    }

    public void enrollmentCreated(Enrollment enrollment) {
        publishEnrollment(ENROLLMENT_CREATED, enrollment, null);
    }

    public void enrollmentStatusChanged(Enrollment enrollment, EnrollmentStatus previous) {
        publishEnrollment(ENROLLMENT_STATUS_CHANGED, enrollment, previous);
    }

    public void attendanceMarked(Attendance attendance, Lesson lesson, AttendanceStatus previous) {
        var payload = new AttendancePayload(attendance.getId(), lesson.getId(), lesson.getGroup().getId(),
                attendance.getStudentId(), lesson.getLessonDate(), attendance.getStatus().name(),
                previous == null ? null : previous.name());
        publisher.publish(new OutboundEvent(Topics.ATTENDANCE, attendance.getStudentId().toString(),
                ATTENDANCE_MARKED, VERSION, attendance.getId(), payload));
    }

    private void publishGroup(String type, Group group) {
        Course course = group.getCourse();
        var payload = new GroupPayload(group.getId(), course.getId(), course.getName(), course.getSubject().getId(),
                group.getTeacherId(), group.getName(), group.getStatus().name(),
                course.getGradingScheme().getCode().name(), course.getGradingScheme().getConfig(),
                new EnumMap<>(course.getWeights()), course.getMonthlyPrice());
        publisher.publish(new OutboundEvent(Topics.GROUP, group.getId().toString(), type, VERSION, group.getId(),
                payload));
    }

    private void publishEnrollment(String type, Enrollment enrollment, EnrollmentStatus previous) {
        Group group = enrollment.getGroup();
        var payload = new EnrollmentPayload(enrollment.getId(), group.getId(), enrollment.getStudentId(),
                enrollment.getStatus().name(), previous == null ? null : previous.name(), enrollment.getJoinedAt(),
                enrollment.getLeftAt(), group.getCourse().getMonthlyPrice());
        publisher.publish(new OutboundEvent(Topics.ENROLLMENT, enrollment.getStudentId().toString(), type, VERSION,
                enrollment.getId(), payload));
    }

    public record GroupPayload(UUID groupId, UUID courseId, String courseName, UUID subjectId, UUID teacherId,
                               String name, String status, String gradingSchemeCode, JsonNode gradingConfig,
                               Map<GradeComponent, BigDecimal> weights, BigDecimal monthlyPrice) {
    }

    public record EnrollmentPayload(UUID enrollmentId, UUID groupId, UUID studentId, String status,
                                    String previousStatus, LocalDate joinedAt, LocalDate leftAt,
                                    BigDecimal monthlyPrice) {
    }

    public record AttendancePayload(UUID attendanceId, UUID lessonId, UUID groupId, UUID studentId,
                                    LocalDate lessonDate, String status, String previousStatus) {
    }
}
