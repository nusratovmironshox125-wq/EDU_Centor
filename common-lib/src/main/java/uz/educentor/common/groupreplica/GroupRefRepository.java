package uz.educentor.common.groupreplica;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GroupRefRepository extends JpaRepository<GroupRef, UUID> {

    List<GroupRef> findByTeacherId(UUID teacherId);
}
