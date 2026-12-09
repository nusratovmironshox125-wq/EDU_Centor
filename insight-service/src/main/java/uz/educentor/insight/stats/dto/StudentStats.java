package uz.educentor.insight.stats.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * @param totalDebt null when the viewer may not see amounts (teacher)
 */
public record StudentStats(UUID studentId, String fullName, String period, List<StudentGroupStats> groups,
                           BigDecimal totalDebt) {
}
