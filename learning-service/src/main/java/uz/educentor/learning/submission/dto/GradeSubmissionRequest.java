package uz.educentor.learning.submission.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * @param score points from 0 to the assignment's max score
 */
public record GradeSubmissionRequest(@NotNull @DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal score) {
}
