package uz.educentor.insight.assignment.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * {@code submission.created} payload.
 */
public record SubmissionFact(UUID submissionId, UUID assignmentId, UUID groupId, UUID studentId, int version,
                             Instant submittedAt, boolean late) {
}
