package uz.educentor.auth.parent.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

/**
 * M:N link between a parent and a student.
 */
@Getter
@Entity
@Table(name = "parent_student")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ParentStudent {

    @EmbeddedId
    private ParentStudentId id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ParentStudent(ParentStudentId id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ParentStudent that && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
