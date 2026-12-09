package uz.educentor.insight.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.insight.assignment.dto.AssignmentFact;
import uz.educentor.insight.assignment.dto.SubmissionFact;
import uz.educentor.insight.assignment.service.AssignmentInsightService;
import uz.educentor.insight.attendance.dto.AttendanceFact;
import uz.educentor.insight.attendance.service.AttendanceInsightService;
import uz.educentor.insight.grade.dto.GradeFact;
import uz.educentor.insight.grade.service.GradeInsightService;
import uz.educentor.insight.payment.dto.PaymentStatusFact;
import uz.educentor.insight.payment.service.PaymentInsightService;
import uz.educentor.insight.realtime.InsightDataChanged;
import uz.educentor.insight.video.dto.VideoCompletedFact;
import uz.educentor.insight.video.dto.VideoWatchedFact;
import uz.educentor.insight.video.service.VideoInsightService;

/**
 * Routes events of other services to the aggregates. Runs inside the {@code IdempotentConsumer} transaction,
 * so a repeated event is skipped, and every aggregate is recomputed from stored facts, so a late or repeated
 * fact does not break it either.
 */
@Component
@RequiredArgsConstructor
public class InsightEventHandler {

    public static final String ATTENDANCE_MARKED = "attendance.marked";
    public static final String ASSIGNMENT_CREATED = "assignment.created";
    public static final String SUBMISSION_CREATED = "submission.created";
    public static final String GRADE_ASSIGNED = "grade.assigned";
    public static final String PAYMENT_STATUS_CHANGED = "payment-status.changed";
    public static final String VIDEO_WATCHED = "video.watched";
    public static final String VIDEO_COMPLETED = "video.completed";

    private final EventEnvelopeReader reader;
    private final AttendanceInsightService attendance;
    private final GradeInsightService grades;
    private final AssignmentInsightService assignments;
    private final PaymentInsightService payments;
    private final VideoInsightService videos;
    private final ApplicationEventPublisher applicationEvents;

    public void handle(EventEnvelope envelope) {
        switch (envelope.eventType()) {
            case ATTENDANCE_MARKED -> {
                AttendanceFact fact = reader.payload(envelope, AttendanceFact.class);
                attendance.apply(fact, envelope.occurredAt());
                changed("attendance", fact.studentId(), fact.groupId());
            }
            case GRADE_ASSIGNED -> {
                GradeFact fact = reader.payload(envelope, GradeFact.class);
                grades.apply(fact, envelope.occurredAt());
                changed("grade", fact.studentId(), fact.groupId());
            }
            case ASSIGNMENT_CREATED -> {
                AssignmentFact fact = reader.payload(envelope, AssignmentFact.class);
                assignments.applyAssignment(fact);
                changed("assignment", null, fact.groupId());
            }
            case SUBMISSION_CREATED -> {
                SubmissionFact fact = reader.payload(envelope, SubmissionFact.class);
                assignments.applySubmission(fact);
                changed("assignment", fact.studentId(), fact.groupId());
            }
            case PAYMENT_STATUS_CHANGED -> {
                PaymentStatusFact fact = reader.payload(envelope, PaymentStatusFact.class);
                payments.apply(fact, envelope.occurredAt());
                changed("payment", fact.studentId(), fact.groupId());
            }
            case VIDEO_WATCHED -> {
                VideoWatchedFact fact = reader.payload(envelope, VideoWatchedFact.class);
                videos.applyWatched(fact);
                changed("video", fact.studentId(), fact.groupId());
            }
            case VIDEO_COMPLETED -> {
                VideoCompletedFact fact = reader.payload(envelope, VideoCompletedFact.class);
                videos.applyCompleted(fact);
                changed("video", fact.studentId(), fact.groupId());
            }
            default -> {
                // payment.received and other types carry nothing the aggregates need
            }
        }
    }

    private void changed(String kind, java.util.UUID studentId, java.util.UUID groupId) {
        applicationEvents.publishEvent(new InsightDataChanged(kind, studentId, groupId));
    }
}
