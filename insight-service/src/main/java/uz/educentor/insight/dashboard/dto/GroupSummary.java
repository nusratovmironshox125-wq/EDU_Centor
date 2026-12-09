package uz.educentor.insight.dashboard.dto;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record GroupSummary(UUID groupId, String name, String courseName, int students, BigDecimal attendancePercent,
                           BigDecimal averageGrade, Map<String, Integer> paymentStatusCounts,
                           Map<String, Integer> riskCounts) {
}
