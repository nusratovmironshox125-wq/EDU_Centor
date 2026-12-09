package uz.educentor.common.replica;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record ParentChildId(
        @Column(name = "parent_id", nullable = false) UUID parentId,
        @Column(name = "student_id", nullable = false) UUID studentId
) implements Serializable {
}
