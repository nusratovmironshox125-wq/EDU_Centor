package uz.educentor.learning.quiz.dto;

import java.util.List;
import java.util.UUID;

/**
 * Quiz as a student sees it: no field tells which option is correct (BR-12).
 */
public record StudentQuizResponse(UUID id, UUID assignmentId, int timeLimitMin, int maxAttempts, int attemptsUsed,
                                  List<Question> questions) {

    public record Question(UUID id, String text, List<Option> options) {
    }

    public record Option(UUID id, String text) {
    }
}
