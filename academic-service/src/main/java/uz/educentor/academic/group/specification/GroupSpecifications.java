package uz.educentor.academic.group.specification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.academic.group.entity.GroupStatus;

import java.util.Locale;
import java.util.UUID;

public final class GroupSpecifications {

    private GroupSpecifications() {
    }

    public static Specification<Group> filter(UUID courseId, UUID teacherId, GroupStatus status, String query) {
        return Specification.allOf(
                (root, cq, cb) -> courseId == null ? null : cb.equal(root.get("course").get("id"), courseId),
                (root, cq, cb) -> teacherId == null ? null : cb.equal(root.get("teacherId"), teacherId),
                (root, cq, cb) -> status == null ? null : cb.equal(root.get("status"), status),
                (root, cq, cb) -> !StringUtils.hasText(query) ? null
                        : cb.like(cb.lower(root.get("name")), "%" + query.trim().toLowerCase(Locale.ROOT) + "%"));
    }
}
