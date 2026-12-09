package uz.educentor.insight.dashboard.dto;

import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.stats.dto.GroupStats;

import java.util.List;
import java.util.UUID;

/**
 * Teacher's groups with every student (payment badges only, BR-15) and the students at risk.
 */
public record TeacherDashboard(UUID teacherId, List<GroupStats> groups, List<RiskRow> atRisk) {
}
