package uz.educentor.academic.group.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.academic.group.entity.Group;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupRepository extends JpaRepository<Group, UUID>, JpaSpecificationExecutor<Group> {

    /**
     * BR-01: takes one seat only if a seat is free. Returns 0 when the group is full.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}groups SET enrolled_count = enrolled_count + 1
            WHERE id = :id AND enrolled_count < capacity
            """, nativeQuery = true)
    int reserveSeat(@Param("id") UUID id);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}groups SET enrolled_count = enrolled_count - 1
            WHERE id = :id AND enrolled_count > 0
            """, nativeQuery = true)
    int releaseSeat(@Param("id") UUID id);

    @Query(value = "SELECT enrolled_count FROM {h-schema}groups WHERE id = :id", nativeQuery = true)
    int currentEnrolledCount(@Param("id") UUID id);

    boolean existsByCourseId(UUID courseId);

    @EntityGraph(attributePaths = {"course", "course.gradingScheme"})
    List<Group> findByCourseId(UUID courseId);

    @EntityGraph(attributePaths = {"course", "course.gradingScheme"})
    Optional<Group> findWithCourseById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"course"})
    Page<Group> findAll(Specification<Group> specification, Pageable pageable);
}
