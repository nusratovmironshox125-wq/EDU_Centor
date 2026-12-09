package uz.educentor.learning.quiz.dto;

import java.util.List;
import java.util.UUID;

/**
 * Quiz with the correct answers; only for the group's teacher and admins.
 */
public record TeacherQuizResponse(UUID id, UUID assignmentId, int timeLimitMin, int maxAttempts,
                                  List<Question> questions) {

    public record Question(UUID id, String text, List<Option> options) {
    }

    public record Option(UUID id, String text, boolean correct) {
    }
}
