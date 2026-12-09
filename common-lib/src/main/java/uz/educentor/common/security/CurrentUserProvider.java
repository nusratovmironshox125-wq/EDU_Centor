package uz.educentor.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import uz.educentor.common.exception.UnauthorizedException;

/**
 * Gives services the authenticated user without touching Spring Security classes directly.
 */
public class CurrentUserProvider {

    public AuthenticatedUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new UnauthorizedException("Authentication required");
    }
}
