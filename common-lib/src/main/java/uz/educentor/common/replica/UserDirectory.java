package uz.educentor.common.replica;

import uz.educentor.common.security.Role;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Read side of the user replica, for services that need names, roles or parents of users.
 */
public interface UserDirectory {

    /**
     * @throws uz.educentor.common.exception.BusinessException if the user is unknown, inactive or has another role
     */
    UserProfile requireActive(UUID userId, Role role);

    Map<UUID, UserProfile> findAll(Collection<UUID> userIds);

    Collection<UUID> parentsOf(UUID studentId);

    /** Ids of active users with the role (for example every admin, to push live updates). */
    Collection<UUID> activeIdsWithRole(Role role);
}
