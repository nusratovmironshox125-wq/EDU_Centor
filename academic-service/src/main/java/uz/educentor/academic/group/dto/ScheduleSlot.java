package uz.educentor.academic.group.dto;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record ScheduleSlot(@NotNull DayOfWeek weekday, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {
}
