package uz.educentor.insight.grade.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code grade.assigned} payload (see docs/events.md).
 */
public record GradeFact(UUID gradeId, UUID studentId, UUID groupId, String component, String sourceType,
                        UUID sourceId, String title, BigDecimal valuePercent, BigDecimal previousPercent) {
}
