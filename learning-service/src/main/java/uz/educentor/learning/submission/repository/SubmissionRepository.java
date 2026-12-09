package uz.educentor.learning.submission.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.learning.submission.entity.Submission;

import java.util.List;
import java.util.UUID;

public interface SubmissionRepository extends JpaRepository<Submission, UUID> {

    @Query("select coalesce(max(s.version), 0) from Submission s "
            + "where s.assignmentId = :assignmentId and s.studentId = :studentId")
    int lastVersion(@Param("assignmentId") UUID assignmentId, @Param("studentId") UUID studentId);

    /** Latest version of every student for an assignment. */
    @Query("""
            select s from Submission s
            where s.assignmentId = :assignmentId
              and s.version = (select max(x.version) from Submission x
                               where x.assignmentId = s.assignmentId and x.studentId = s.studentId)
            order by s.submittedAt""")
    List<Submission> findLatest(@Param("assignmentId") UUID assignmentId);

    List<Submission> findByAssignmentIdAndStudentIdOrderByVersionAsc(UUID assignmentId, UUID studentId);

    boolean existsByAssignmentId(UUID assignmentId);
}
