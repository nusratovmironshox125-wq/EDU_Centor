package uz.educentor.academic.course.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import uz.educentor.academic.course.entity.Course;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID>, JpaSpecificationExecutor<Course> {

    boolean existsBySubjectId(UUID subjectId);

    @Override
    @EntityGraph(attributePaths = {"subject", "gradingScheme"})
    Page<Course> findAll(Specification<Course> specification, Pageable pageable);

    @EntityGraph(attributePaths = {"subject", "gradingScheme"})
    Optional<Course> findWithDetailsById(UUID id);
}
