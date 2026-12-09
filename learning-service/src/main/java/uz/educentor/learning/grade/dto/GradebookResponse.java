package uz.educentor.learning.grade.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record GradebookResponse(UUID groupId, String groupName, Map<String, BigDecimal> weights,
                                List<Row> students) {

    public record Row(UUID studentId, String fullName, int gradeCount, FinalGradeResponse finalGrade) {
    }
}
