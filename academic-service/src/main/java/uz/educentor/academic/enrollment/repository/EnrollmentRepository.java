package uz.educentor.academic.enrollment.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.academic.enrollment.entity.Enrollment;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {

    Optional<Enrollment> findByGroupIdAndStudentId(UUID groupId, UUID studentId);

    @EntityGraph(attributePaths = {"group", "group.course"})
    Optional<Enrollment> findWithGroupById(UUID id);

    List<Enrollment> findByGroupIdOrderByJoinedAtAsc(UUID groupId);

    List<Enrollment> findByGroupIdAndStatus(UUID groupId, EnrollmentStatus status);

    @Query("""
            SELECT COUNT(e) > 0 FROM Enrollment e
            WHERE e.studentId = :studentId AND e.group.teacherId = :teacherId
            """)
    boolean existsByStudentIdAndGroupTeacherId(@Param("studentId") UUID studentId,
                                               @Param("teacherId") UUID teacherId);

    @Query("SELECT e.studentId FROM Enrollment e WHERE e.group.id = :groupId AND e.status IN :statuses")
    List<UUID> findStudentIds(@Param("groupId") UUID groupId,
                              @Param("statuses") Collection<EnrollmentStatus> statuses);
}
