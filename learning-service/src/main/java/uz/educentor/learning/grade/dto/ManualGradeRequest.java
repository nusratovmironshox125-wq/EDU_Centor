package uz.educentor.learning.grade.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A grade typed in by the teacher, for example an exam (component defaults to EXAM).
 */
public record ManualGradeRequest(
        @NotNull UUID studentId,
        GradeComponent component,
        @NotBlank @Size(max = 200) String title,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal valuePercent
) {
}
