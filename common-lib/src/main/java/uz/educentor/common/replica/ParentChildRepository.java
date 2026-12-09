package uz.educentor.common.replica;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ParentChildRepository extends JpaRepository<ParentChild, ParentChildId> {

    @Query("SELECT pc.id.parentId FROM ParentChild pc WHERE pc.id.studentId = :studentId")
    List<UUID> findParentIds(@Param("studentId") UUID studentId);
}
