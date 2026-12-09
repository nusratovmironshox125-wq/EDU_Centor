package uz.educentor.learning.grading.domain;

import java.math.BigDecimal;

/**
 * A percent converted to a scheme.
 *
 * @param schemeCode the scheme that produced the result
 * @param percent    the input, 0–100 with 2 decimals
 * @param display    the grade as shown to people, for example {@code "5"}, {@code "B2"} or {@code "PASS"}
 */
public record GradeResult(String schemeCode, BigDecimal percent, String display) {
}
