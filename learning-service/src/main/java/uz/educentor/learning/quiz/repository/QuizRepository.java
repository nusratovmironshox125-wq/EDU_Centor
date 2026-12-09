package uz.educentor.learning.quiz.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.learning.quiz.entity.Quiz;

import java.util.Optional;
import java.util.UUID;

public interface QuizRepository extends JpaRepository<Quiz, UUID> {

    boolean existsByAssignmentId(UUID assignmentId);

    Optional<Quiz> findByAssignmentId(UUID assignmentId);

    @EntityGraph(attributePaths = "questions")
    Optional<Quiz> findWithQuestionsById(UUID id);
}
