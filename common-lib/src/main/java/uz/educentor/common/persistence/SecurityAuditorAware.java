package uz.educentor.common.persistence;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import uz.educentor.common.security.AuthenticatedUser;

import java.util.Optional;
import java.util.UUID;

/**
 * Supplies the current user id for {@code @CreatedBy}.
 */
public class SecurityAuditorAware implements AuditorAware<UUID> {

    @Override
    public Optional<UUID> getCurrentAuditor() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(AuthenticatedUser.class::isInstance)
                .map(principal -> ((AuthenticatedUser) principal).id());
    }
}
