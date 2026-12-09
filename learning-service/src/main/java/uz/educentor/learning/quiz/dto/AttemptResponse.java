package uz.educentor.learning.quiz.dto;

import uz.educentor.learning.quiz.entity.AttemptStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * @param secondsLeft time left by the server clock, 0 when the time is over
 * @param answers     questionId → chosen optionId
 */
public record AttemptResponse(UUID id, UUID quizId, AttemptStatus status, Instant startedAt, Instant deadlineAt,
                              long secondsLeft, Map<UUID, UUID> answers) {
}
