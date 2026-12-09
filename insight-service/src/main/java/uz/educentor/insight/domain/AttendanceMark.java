package uz.educentor.insight.domain;

import java.time.LocalDate;

public record AttendanceMark(LocalDate lessonDate, AttendanceStatus status) {
}
