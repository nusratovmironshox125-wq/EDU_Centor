package uz.educentor.insight.attendance.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AttendanceReportRow(UUID studentId, String fullName, UUID groupId, String groupName, int total,
                                  int present, int late, int absent, BigDecimal percent) {
}
