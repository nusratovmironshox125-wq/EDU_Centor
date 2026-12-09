package uz.educentor.academic.policy;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;

import java.util.UUID;

/**
 * BR-14 for groups: admins see every group, a teacher only the groups they teach.
 */
@Component
@RequiredArgsConstructor
public class GroupAccessPolicy {

    private final CurrentUserProvider currentUser;
    private final GroupRepository groups;

    /**
     * Admin, or the teacher of this group.
     */
    public void assertCanAccess(UUID groupId) {
        AuthenticatedUser user = currentUser.current();
        if (user.hasRole(Role.ADMIN)) {
            return;
        }
        UUID teacherId = groups.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId))
                .getTeacherId();
        if (!(user.hasRole(Role.TEACHER) && user.id().equals(teacherId))) {
            throw new AccessDeniedException("Not your group");
        }
    }

    /**
     * Teachers always search only their own groups, whatever filter they send.
     */
    public UUID restrictTeacherFilter(UUID requestedTeacherId) {
        AuthenticatedUser user = currentUser.current();
        return user.hasRole(Role.TEACHER) ? user.id() : requestedTeacherId;
    }
}
