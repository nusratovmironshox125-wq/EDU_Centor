package uz.educentor.learning.assignment.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.learning.assignment.entity.Assignment;

import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    Page<Assignment> findByGroupId(UUID groupId, Pageable pageable);
}
