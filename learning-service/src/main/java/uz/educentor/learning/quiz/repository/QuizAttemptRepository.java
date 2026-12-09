package uz.educentor.learning.quiz.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.learning.quiz.entity.AttemptStatus;
import uz.educentor.learning.quiz.entity.QuizAttempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from QuizAttempt a where a.id = :id")
    Optional<QuizAttempt> findForUpdate(@Param("id") UUID id);

    List<QuizAttempt> findByQuizIdAndStudentIdOrderByStartedAtAsc(UUID quizId, UUID studentId);

    Optional<QuizAttempt> findByQuizIdAndStudentIdAndStatus(UUID quizId, UUID studentId, AttemptStatus status);

    boolean existsByQuizId(UUID quizId);

    /** Running attempts whose time is over; rows locked by another node are skipped. */
    @Query(value = """
            SELECT id FROM {h-schema}quiz_attempts
            WHERE status = 'IN_PROGRESS' AND deadline_at <= :now
            ORDER BY deadline_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    List<UUID> lockExpired(@Param("now") Instant now, @Param("limit") int limit);
}
