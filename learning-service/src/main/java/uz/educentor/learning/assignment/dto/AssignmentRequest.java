package uz.educentor.learning.assignment.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.learning.assignment.entity.AssignmentType;
import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * @param component ASSIGNMENT (default) or EXAM; QUIZ assignments always count as QUIZ
 */
public record AssignmentRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10_000) String description,
        @NotNull AssignmentType type,
        @NotNull Instant deadline,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal maxScore,
        GradeComponent component
) {
}
