package uz.educentor.learning.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;
import uz.educentor.learning.assignment.entity.Assignment;
import uz.educentor.learning.grade.entity.Grade;
import uz.educentor.learning.submission.entity.Submission;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Publishes {@code edu.learning} events (see docs/events.md).
 */
@Component
@RequiredArgsConstructor
public class LearningEventPublisher {

    public static final String ASSIGNMENT_CREATED = "assignment.created";
    public static final String GRADE_ASSIGNED = "grade.assigned";
    public static final String SUBMISSION_CREATED = "submission.created";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void assignmentCreated(Assignment assignment) {
        var payload = new AssignmentPayload(assignment.getId(), assignment.getGroupId(), assignment.getTitle(),
                assignment.getType().name(), assignment.getComponent().name(), assignment.getDeadline(),
                assignment.getMaxScore());
        publisher.publish(new OutboundEvent(Topics.LEARNING, assignment.getGroupId().toString(), ASSIGNMENT_CREATED,
                VERSION, assignment.getId(), payload));
    }

    public void gradeAssigned(Grade grade, BigDecimal previousPercent) {
        var payload = new GradePayload(grade.getId(), grade.getStudentId(), grade.getGroupId(),
                grade.getComponent().name(), grade.getSourceType().name(), grade.getSourceId(), grade.getTitle(),
                grade.getValuePercent(), previousPercent);
        publisher.publish(new OutboundEvent(Topics.LEARNING, grade.getStudentId().toString(), GRADE_ASSIGNED, VERSION,
                grade.getId(), payload));
    }

    public void submissionCreated(Submission submission, UUID groupId) {
        var payload = new SubmissionPayload(submission.getId(), submission.getAssignmentId(), groupId,
                submission.getStudentId(), submission.getVersion(), submission.getSubmittedAt(), submission.isLate());
        publisher.publish(new OutboundEvent(Topics.LEARNING, submission.getStudentId().toString(), SUBMISSION_CREATED,
                VERSION, submission.getId(), payload));
    }

    public record AssignmentPayload(UUID assignmentId, UUID groupId, String title, String type, String component,
                                    Instant deadline, BigDecimal maxScore) {
    }

    public record SubmissionPayload(UUID submissionId, UUID assignmentId, UUID groupId, UUID studentId, int version,
                                    Instant submittedAt, boolean late) {
    }

    public record GradePayload(UUID gradeId, UUID studentId, UUID groupId, String component, String sourceType,
                               UUID sourceId, String title, BigDecimal valuePercent, BigDecimal previousPercent) {
    }
}
