package uz.educentor.learning.grade.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.learning.grade.entity.Grade;
import uz.educentor.learning.grade.entity.GradeSourceType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GradeRepository extends JpaRepository<Grade, UUID> {

    Optional<Grade> findByStudentIdAndSourceTypeAndSourceId(UUID studentId, GradeSourceType sourceType,
                                                             UUID sourceId);

    List<Grade> findByGroupId(UUID groupId);

    List<Grade> findByStudentIdOrderByCreatedAtAsc(UUID studentId);

    List<Grade> findByStudentIdAndGroupIdOrderByCreatedAtAsc(UUID studentId, UUID groupId);

    List<Grade> findBySourceTypeAndSourceIdAndStudentIdIn(GradeSourceType sourceType, UUID sourceId,
                                                          Collection<UUID> studentIds);
}
