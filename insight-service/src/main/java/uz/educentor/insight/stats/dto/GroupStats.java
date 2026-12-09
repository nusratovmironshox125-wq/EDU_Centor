package uz.educentor.insight.stats.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Statistics of a group from the aggregates. Averages are over students that have a value.
 */
public record GroupStats(UUID groupId, String name, String courseName, UUID teacherId, String period,
                         int students, BigDecimal attendancePercent, BigDecimal averageGrade,
                         Map<String, Integer> paymentStatusCounts, Map<String, Integer> riskCounts,
                         List<GroupStudentRow> rows) {
}
