package uz.educentor.auth.parent.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.auth.parent.entity.ParentStudent;
import uz.educentor.auth.parent.entity.ParentStudentId;

import java.util.List;
import java.util.UUID;

public interface ParentStudentRepository extends JpaRepository<ParentStudent, ParentStudentId> {

    @Query("SELECT ps.id.studentId FROM ParentStudent ps WHERE ps.id.parentId = :parentId")
    List<UUID> findStudentIds(@Param("parentId") UUID parentId);
}
