package uz.educentor.academic.lesson.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.academic.lesson.entity.Lesson;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {

    @Query("""
            SELECT l FROM Lesson l
            WHERE l.group.id = :groupId
              AND (CAST(:fromDate AS date) IS NULL OR l.lessonDate >= :fromDate)
              AND (CAST(:toDate AS date) IS NULL OR l.lessonDate <= :toDate)
            """)
    Page<Lesson> search(@Param("groupId") UUID groupId, @Param("fromDate") LocalDate from,
                        @Param("toDate") LocalDate to, Pageable pageable);

    @EntityGraph(attributePaths = {"group"})
    Optional<Lesson> findWithGroupById(UUID id);
}
