package uz.educentor.insight.stats.dto;

import uz.educentor.insight.attendance.dto.AttendanceReportRow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AttendanceReport(UUID groupId, LocalDate from, LocalDate to, BigDecimal averagePercent,
                               List<AttendanceReportRow> rows) {
}
