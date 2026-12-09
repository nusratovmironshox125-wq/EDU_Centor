package uz.educentor.insight.stats.dto;

import uz.educentor.insight.domain.risk.RiskLevel;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code paymentStatus} is the badge of the current month; {@code debt} is null for teachers (BR-15).
 */
public record GroupStudentRow(UUID studentId, String fullName, BigDecimal attendancePercent, int consecutiveAbsent,
                              BigDecimal averageGrade, BigDecimal gradeTrend, int videosCompleted,
                              String paymentStatus, BigDecimal debt, RiskLevel riskLevel, Integer riskScore) {
}
