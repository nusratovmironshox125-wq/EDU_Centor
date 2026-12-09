package uz.educentor.auth.user.policy;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;

import java.util.UUID;

/**
 * Ownership rules for user resources (BR-14).
 */
@Component
@RequiredArgsConstructor
public class UserAccessPolicy {

    private final CurrentUserProvider currentUser;

    /**
     * Admin sees every parent; a parent sees only their own children list.
     */
    public void assertCanViewChildren(UUID parentId) {
        AuthenticatedUser user = currentUser.current();
        if (user.hasRole(Role.ADMIN) || user.hasRole(Role.PARENT) && user.id().equals(parentId)) {
            return;
        }
        throw new AccessDeniedException("Not your children");
    }
}
