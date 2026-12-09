package uz.educentor.common.groupreplica;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GroupStudentRepository extends JpaRepository<GroupStudent, GroupStudentId> {

    @Query("select gs.id.studentId from GroupStudent gs where gs.id.groupId = :groupId and gs.status = :status")
    List<UUID> findStudentIds(@Param("groupId") UUID groupId, @Param("status") String status);

    List<GroupStudent> findByStatus(String status);

    List<GroupStudent> findByIdGroupId(UUID groupId);

    @Query("select gs.id.groupId from GroupStudent gs where gs.id.studentId = :studentId")
    List<UUID> findGroupIds(@Param("studentId") UUID studentId);

    @Query("""
            select count(gs) > 0 from GroupStudent gs, GroupRef g
            where g.id = gs.id.groupId and gs.id.studentId = :studentId and g.teacherId = :teacherId""")
    boolean isStudentOfTeacher(@Param("studentId") UUID studentId, @Param("teacherId") UUID teacherId);
}
