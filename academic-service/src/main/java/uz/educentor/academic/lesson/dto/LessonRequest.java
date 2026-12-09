package uz.educentor.academic.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record LessonRequest(@NotNull LocalDate lessonDate, @NotBlank @Size(max = 200) String topic) {
}
