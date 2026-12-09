package uz.educentor.auth.user.specification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import uz.educentor.auth.user.entity.User;
import uz.educentor.common.security.Role;

import java.util.Locale;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> filter(Role role, Boolean active, String query) {
        return Specification.allOf(hasRole(role), hasActive(active), matches(query));
    }

    static Specification<User> hasRole(Role role) {
        return (root, cq, cb) -> role == null ? null : cb.equal(root.get("role"), role);
    }

    static Specification<User> hasActive(Boolean active) {
        return (root, cq, cb) -> active == null ? null : cb.equal(root.get("active"), active);
    }

    static Specification<User> matches(String query) {
        return (root, cq, cb) -> {
            if (!StringUtils.hasText(query)) {
                return null;
            }
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(root.get("phone"), pattern),
                    cb.like(cb.lower(root.get("email")), pattern));
        };
    }
}
