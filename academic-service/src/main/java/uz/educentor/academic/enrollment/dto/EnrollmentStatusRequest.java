package uz.educentor.academic.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;

public record EnrollmentStatusRequest(@NotNull EnrollmentStatus status) {
}
