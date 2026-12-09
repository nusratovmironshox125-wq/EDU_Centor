package uz.educentor.academic.attendance.dto;

import uz.educentor.academic.attendance.entity.AttendanceStatus;

import java.time.LocalDate;
import java.util.UUID;

public record StudentAttendanceRecord(UUID lessonId, UUID groupId, LocalDate lessonDate, String topic,
                                      AttendanceStatus status) {
}
