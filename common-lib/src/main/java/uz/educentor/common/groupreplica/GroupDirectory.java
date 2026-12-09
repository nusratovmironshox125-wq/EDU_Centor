package uz.educentor.common.groupreplica;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Read side of the group replica for services that work with academic groups.
 */
public interface GroupDirectory {

    Optional<GroupRef> findGroup(UUID groupId);

    GroupRef requireGroup(UUID groupId);

    boolean isActiveStudent(UUID groupId, UUID studentId);

    /** Whether the student was ever enrolled in the group (any status). */
    boolean isMember(UUID groupId, UUID studentId);

    List<UUID> activeStudentIds(UUID groupId);

    List<UUID> groupIdsOfStudent(UUID studentId);

    boolean isStudentOfTeacher(UUID studentId, UUID teacherId);

    List<GroupRef> allGroups();

    List<GroupStudent> enrollmentsWithStatus(String status);

    List<GroupStudent> enrollmentsOfGroup(UUID groupId);
}
