package uz.educentor.academic.lesson.dto;

import java.time.LocalDate;
import java.util.UUID;

public record LessonResponse(UUID id, UUID groupId, LocalDate lessonDate, String topic) {
}
