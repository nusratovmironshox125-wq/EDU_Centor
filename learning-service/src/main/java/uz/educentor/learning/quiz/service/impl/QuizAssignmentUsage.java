package uz.educentor.learning.quiz.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.learning.assignment.service.AssignmentUsage;
import uz.educentor.learning.quiz.repository.QuizAttemptRepository;
import uz.educentor.learning.quiz.repository.QuizRepository;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class QuizAssignmentUsage implements AssignmentUsage {

    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;

    @Override
    public boolean isUsed(UUID assignmentId) {
        return quizzes.findByAssignmentId(assignmentId).map(quiz -> attempts.existsByQuizId(quiz.getId()))
                .orElse(false);
    }
}
