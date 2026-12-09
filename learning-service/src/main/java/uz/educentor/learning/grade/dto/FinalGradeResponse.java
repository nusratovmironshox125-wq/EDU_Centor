package uz.educentor.learning.grade.dto;

import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.util.Map;

/**
 * @param percent final percent (BR-08), {@code null} while nothing weighted is graded
 * @param grade   the percent in the course scheme (BR-09), {@code null} together with percent
 */
public record FinalGradeResponse(String schemeCode, Map<GradeComponent, BigDecimal> componentAverages,
                                 BigDecimal percent, String grade) {
}
