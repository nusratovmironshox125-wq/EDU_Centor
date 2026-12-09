package uz.educentor.common.groupreplica;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record GroupStudentId(
        @Column(name = "group_id", nullable = false) UUID groupId,
        @Column(name = "student_id", nullable = false) UUID studentId
) implements Serializable {
}
