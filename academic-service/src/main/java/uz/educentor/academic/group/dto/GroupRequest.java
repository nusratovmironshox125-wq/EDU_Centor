package uz.educentor.academic.group.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import uz.educentor.academic.group.entity.GroupStatus;

import java.util.UUID;

public record GroupRequest(
        @NotNull UUID courseId,
        @NotNull UUID teacherId,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 50) String room,
        @NotNull @Positive @Max(500) Integer capacity,
        @NotNull GroupStatus status
) {
}
