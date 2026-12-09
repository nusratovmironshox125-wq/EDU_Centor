package uz.educentor.academic.attendance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.academic.attendance.entity.Attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {

    List<Attendance> findByLessonId(UUID lessonId);

    @Query("""
            SELECT a FROM Attendance a JOIN FETCH a.lesson l JOIN FETCH l.group g
            WHERE a.studentId = :studentId
              AND (CAST(:groupId AS uuid) IS NULL OR g.id = :groupId)
              AND (CAST(:fromDate AS date) IS NULL OR l.lessonDate >= :fromDate)
              AND (CAST(:toDate AS date) IS NULL OR l.lessonDate <= :toDate)
            ORDER BY l.lessonDate DESC
            """)
    List<Attendance> findForStudent(@Param("studentId") UUID studentId, @Param("groupId") UUID groupId,
                                    @Param("fromDate") LocalDate from, @Param("toDate") LocalDate to);
}
