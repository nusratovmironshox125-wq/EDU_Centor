package uz.educentor.academic.course.specification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import uz.educentor.academic.course.entity.Course;

import java.util.Locale;
import java.util.UUID;

public final class CourseSpecifications {

    private CourseSpecifications() {
    }

    public static Specification<Course> filter(UUID subjectId, String query) {
        return Specification.allOf(
                (root, cq, cb) -> subjectId == null ? null : cb.equal(root.get("subject").get("id"), subjectId),
                (root, cq, cb) -> !StringUtils.hasText(query) ? null
                        : cb.like(cb.lower(root.get("name")), "%" + query.trim().toLowerCase(Locale.ROOT) + "%"));
    }
}
