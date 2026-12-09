package uz.educentor.academic.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Bulk save of a lesson's attendance.
 */
public record AttendanceMarkRequest(@NotEmpty @Size(max = 500) List<@Valid AttendanceEntry> entries) {
}
