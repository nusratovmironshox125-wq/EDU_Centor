package uz.educentor.learning.quiz.dto;

import uz.educentor.learning.quiz.entity.AttemptStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AttemptResultResponse(UUID attemptId, UUID quizId, UUID studentId, AttemptStatus status,
                                    Instant startedAt, Instant finishedAt, int correctCount, int totalQuestions,
                                    BigDecimal scorePercent) {
}
