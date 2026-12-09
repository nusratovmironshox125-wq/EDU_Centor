package uz.educentor.auth.parent.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record ParentStudentId(
        @Column(name = "parent_id", nullable = false) UUID parentId,
        @Column(name = "student_id", nullable = false) UUID studentId
) implements Serializable {
}
