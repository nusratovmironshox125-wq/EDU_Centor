package uz.educentor.insight.grade.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * @param trend average of the last grades minus the ones before, in percentage points (null if too few grades)
 */
public record GradeStatsRow(UUID studentId, UUID groupId, BigDecimal average, int count, List<BigDecimal> lastValues,
                            BigDecimal trend) {
}
