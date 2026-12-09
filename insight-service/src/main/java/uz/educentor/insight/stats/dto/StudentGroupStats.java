package uz.educentor.insight.stats.dto;

import uz.educentor.insight.domain.risk.RiskLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One student in one group. {@code debt} is null for teachers (BR-15), risk fields are null for the student.
 */
public record StudentGroupStats(UUID groupId, String groupName, String courseName, BigDecimal attendancePercent,
                                int lessons, int present, int late, int absent, int consecutiveAbsent,
                                BigDecimal averageGrade, int gradeCount, List<BigDecimal> lastGrades,
                                BigDecimal gradeTrend, int videosCompleted, Instant lastWatchedAt,
                                String paymentStatus, BigDecimal debt, Integer overdueDays, RiskLevel riskLevel,
                                Integer riskScore) {
}
