package uz.educentor.learning;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.security.Role;
import uz.educentor.learning.support.LearningIntegrationTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The group replica follows academic events: re-delivery changes nothing, status changes are applied.
 */
class GroupReplicaIntegrationTest extends LearningIntegrationTest {

    @Autowired
    private GroupDirectory groups;

    @Test
    void enrollmentEvents_applyStatusAndStayIdempotent() {
        UUID teacher = support.user(Role.TEACHER);
        UUID groupId = support.group(teacher);
        UUID student = support.user(Role.STUDENT);

        support.enroll(groupId, student, "ACTIVE");
        support.enroll(groupId, student, "ACTIVE");
        assertThat(groups.activeStudentIds(groupId)).containsExactly(student);
        assertThat(groups.isStudentOfTeacher(student, teacher)).isTrue();

        support.enroll(groupId, student, "LEFT");
        assertThat(groups.isActiveStudent(groupId, student)).isFalse();
        assertThat(groups.isMember(groupId, student)).isTrue();
        assertThat(groups.requireGroup(groupId).getWeights()).containsKeys("ASSIGNMENT", "EXAM", "QUIZ");
    }
}
