package uz.educentor.academic.enrollment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

/**
 * @param joinedAt optional, defaults to today
 */
public record EnrollRequest(@NotNull UUID studentId, LocalDate joinedAt) {
}
