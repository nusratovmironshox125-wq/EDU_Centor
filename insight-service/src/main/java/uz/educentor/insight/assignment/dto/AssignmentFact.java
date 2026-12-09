package uz.educentor.insight.assignment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * {@code assignment.created} payload.
 */
public record AssignmentFact(UUID assignmentId, UUID groupId, String title, String type, String component,
                             Instant deadline, BigDecimal maxScore) {
}
