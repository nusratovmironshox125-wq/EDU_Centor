package uz.educentor.common.replica;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * Local copy of a parent-student link, filled from {@code parent.linked} / {@code parent.unlinked}.
 */
@Getter
@Entity
@Table(name = "parent_children")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ParentChild {

    @EmbeddedId
    private ParentChildId id;

    public ParentChild(ParentChildId id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ParentChild that && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
