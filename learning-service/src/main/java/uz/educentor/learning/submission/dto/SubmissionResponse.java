package uz.educentor.learning.submission.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * @param gradePercent the current grade of the assignment for this student, {@code null} if not graded yet
 */
public record SubmissionResponse(UUID id, UUID assignmentId, UUID studentId, String studentName, int version,
                                 String textContent, String link, String fileName, String contentType,
                                 Long sizeBytes, Instant submittedAt, boolean late, BigDecimal gradePercent) {
}
