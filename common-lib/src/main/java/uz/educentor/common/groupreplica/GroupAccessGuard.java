package uz.educentor.common.groupreplica;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;

import java.util.UUID;

/**
 * BR-14 for services that work with groups from the replica.
 * Staff: an admin or the group's teacher. Viewer: staff, an active student of the group or a parent of one.
 */
@RequiredArgsConstructor
public class GroupAccessGuard {

    private final CurrentUserProvider currentUser;
    private final GroupDirectory groups;
    private final UserDirectory users;

    public AuthenticatedUser assertStaff(UUID groupId) {
        AuthenticatedUser user = currentUser.current();
        if (!isStaff(user, groups.requireGroup(groupId))) {
            throw new AccessDeniedException("Not your group");
        }
        return user;
    }

    public AuthenticatedUser assertViewer(UUID groupId) {
        AuthenticatedUser user = currentUser.current();
        GroupRef group = groups.requireGroup(groupId);
        boolean allowed = isStaff(user, group)
                || user.hasRole(Role.STUDENT) && groups.isActiveStudent(groupId, user.id())
                || user.hasRole(Role.PARENT) && user.children().stream()
                .anyMatch(child -> groups.isActiveStudent(groupId, child));
        if (!allowed) {
            throw new AccessDeniedException("Not a member of this group");
        }
        return user;
    }

    /** Admin, the student, a linked parent, or a teacher of one of the student's groups. */
    public AuthenticatedUser assertCanViewStudent(UUID studentId) {
        AuthenticatedUser user = currentUser.current();
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case STUDENT -> user.id().equals(studentId);
            case PARENT -> user.children().contains(studentId) || users.parentsOf(studentId).contains(user.id());
            case TEACHER -> groups.isStudentOfTeacher(studentId, user.id());
        };
        if (!allowed) {
            throw new AccessDeniedException("Not your student");
        }
        return user;
    }

    private static boolean isStaff(AuthenticatedUser user, GroupRef group) {
        return user.hasRole(Role.ADMIN) || user.hasRole(Role.TEACHER) && user.id().equals(group.getTeacherId());
    }
}
