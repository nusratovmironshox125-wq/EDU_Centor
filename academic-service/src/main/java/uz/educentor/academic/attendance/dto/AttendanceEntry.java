package uz.educentor.academic.attendance.dto;

import jakarta.validation.constraints.NotNull;
import uz.educentor.academic.attendance.entity.AttendanceStatus;

import java.util.UUID;

public record AttendanceEntry(@NotNull UUID studentId, @NotNull AttendanceStatus status) {
}
