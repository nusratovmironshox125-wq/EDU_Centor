package uz.educentor.academic.enrollment.dto;

import uz.educentor.academic.enrollment.entity.EnrollmentStatus;

import java.time.LocalDate;
import java.util.UUID;

public record EnrollmentResponse(
        UUID id,
        UUID groupId,
        UUID studentId,
        EnrollmentStatus status,
        LocalDate joinedAt,
        LocalDate leftAt
) {
}
