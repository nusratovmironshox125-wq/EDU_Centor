package uz.educentor.insight.attendance.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code attendance.marked} payload (see docs/events.md).
 */
public record AttendanceFact(UUID attendanceId, UUID lessonId, UUID groupId, UUID studentId, LocalDate lessonDate,
                             String status, String previousStatus) {
}
