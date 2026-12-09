package uz.educentor.academic.course.dto;

import uz.educentor.academic.course.entity.GradeComponent;
import uz.educentor.academic.gradingscheme.entity.GradingSchemeCode;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record CourseResponse(
        UUID id,
        UUID subjectId,
        String subjectName,
        String name,
        UUID gradingSchemeId,
        GradingSchemeCode gradingSchemeCode,
        Map<GradeComponent, BigDecimal> weights,
        BigDecimal monthlyPrice
) {
}
