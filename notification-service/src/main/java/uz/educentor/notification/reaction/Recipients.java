package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Who should hear about a student or a group, and their names, from the replicas.
 */
@Component
@RequiredArgsConstructor
public class Recipients {

    private final UserDirectory users;
    private final GroupDirectory groups;

    public Collection<UUID> parentsOf(UUID studentId) {
        return users.parentsOf(studentId);
    }

    public List<UUID> activeStudentsOf(UUID groupId) {
        return groups.activeStudentIds(groupId);
    }

    public Optional<UUID> teacherOf(UUID groupId) {
        return groups.findGroup(groupId).map(GroupRef::getTeacherId);
    }

    public String nameOf(UUID userId) {
        return Optional.ofNullable(users.findAll(List.of(userId)).get(userId)).map(UserProfile::getFullName)
                .orElse("O'quvchi");
    }

    public String groupName(UUID groupId) {
        return groups.findGroup(groupId).map(GroupRef::getName).orElse("guruh");
    }
}
