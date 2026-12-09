package uz.educentor.academic.course.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.academic.course.entity.GradeComponent;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * @param weights for example {"ASSIGNMENT": 30, "EXAM": 70}
 */
public record CourseRequest(
        @NotNull UUID subjectId,
        @NotBlank @Size(max = 150) String name,
        @NotNull UUID gradingSchemeId,
        @NotEmpty Map<GradeComponent, BigDecimal> weights,
        @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal monthlyPrice
) {
}
