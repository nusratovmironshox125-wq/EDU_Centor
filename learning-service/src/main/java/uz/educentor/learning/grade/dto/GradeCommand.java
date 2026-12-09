package uz.educentor.learning.grade.dto;

import uz.educentor.learning.grade.entity.GradeSourceType;
import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Internal command used by submissions, quizzes and manual grading.
 *
 * @param gradedBy the teacher, or {@code null} when the system grades (quiz auto-submit)
 */
public record GradeCommand(UUID studentId, UUID groupId, GradeComponent component, GradeSourceType sourceType,
                           UUID sourceId, String title, BigDecimal valuePercent, UUID gradedBy) {
}
