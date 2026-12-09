package uz.educentor.common.security;

import java.security.Principal;
import java.util.Set;
import java.util.UUID;

/**
 * Principal extracted from a validated access token.
 *
 * @param id       user id ({@code sub} claim)
 * @param role     user role
 * @param children linked student ids, filled only for {@link Role#PARENT}
 */
public record AuthenticatedUser(UUID id, Role role, Set<UUID> children) implements Principal {

    public AuthenticatedUser {
        children = children == null ? Set.of() : Set.copyOf(children);
    }

    @Override
    public String getName() {
        return id.toString();
    }

    public boolean hasRole(Role expected) {
        return role == expected;
    }
}
