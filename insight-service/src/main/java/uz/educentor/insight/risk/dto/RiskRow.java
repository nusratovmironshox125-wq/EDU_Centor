package uz.educentor.insight.risk.dto;

import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.domain.risk.RiskReason;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Risk of one student in one group for one week (Monday).
 */
public record RiskRow(UUID id, UUID studentId, String fullName, UUID groupId, String groupName, LocalDate week,
                      int score, RiskLevel level, List<RiskReason> reasons, Instant calculatedAt) {

    public RiskRow withNames(String student, String group) {
        return new RiskRow(id, studentId, student, groupId, group, week, score, level, reasons, calculatedAt);
    }
}
