package uz.educentor.insight.attendance.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AttendanceStatsRow(UUID studentId, UUID groupId, int total, int present, int late, int absent,
                                 int consecutiveAbsent, BigDecimal percent) {
}
