package uz.educentor.insight.dashboard.dto;

import uz.educentor.insight.risk.dto.RiskRow;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Whole center: people, attendance, grades, money of the month, risk radar.
 */
public record AdminDashboard(String period, int activeStudents, int activeGroups, BigDecimal averageAttendance,
                             BigDecimal averageGrade, Map<String, Integer> paymentStatusCounts, BigDecimal totalDebt,
                             int debtors, Map<String, Integer> riskCounts, List<RiskRow> topRisk,
                             List<GroupSummary> groups) {
}
