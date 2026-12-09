package uz.educentor.learning.quiz.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.learning.quiz.entity.AttemptAnswer;

import java.util.List;
import java.util.UUID;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, UUID> {

    List<AttemptAnswer> findByAttemptId(UUID attemptId);
}
