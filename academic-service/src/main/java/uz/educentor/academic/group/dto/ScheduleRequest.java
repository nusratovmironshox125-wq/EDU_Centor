package uz.educentor.academic.group.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ScheduleRequest(@NotNull @Size(max = 14) List<@Valid ScheduleSlot> slots) {
}
