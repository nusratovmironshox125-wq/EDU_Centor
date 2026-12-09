package uz.educentor.academic.enrollment.dto;

import uz.educentor.academic.enrollment.entity.EnrollmentStatus;

import java.time.LocalDate;
import java.util.UUID;

/**
 * A student row of a group.
 *
 * @param paymentStatus colour badge from billing (PAID, PARTIAL, PENDING, OVERDUE, FROZEN); null until known
 */
public record GroupStudentResponse(
        UUID enrollmentId,
        UUID studentId,
        String fullName,
        EnrollmentStatus status,
        LocalDate joinedAt,
        String paymentStatus
) {
}
