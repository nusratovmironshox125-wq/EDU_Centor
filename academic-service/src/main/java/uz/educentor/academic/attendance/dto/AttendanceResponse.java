package uz.educentor.academic.attendance.dto;

import uz.educentor.academic.attendance.entity.AttendanceStatus;

import java.util.UUID;

public record AttendanceResponse(UUID studentId, String fullName, AttendanceStatus status) {
}
