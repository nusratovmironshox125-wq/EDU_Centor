package uz.educentor.common.groupreplica;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Local copy of an enrollment (student in a group), filled from {@code edu.enrollment} events.
 */
@Getter
@Setter
@Entity
@Table(name = "group_students")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupStudent {

    public static final String ACTIVE = "ACTIVE";

    @EmbeddedId
    private GroupStudentId id;

    @Column(name = "enrollment_id", nullable = false)
    private UUID enrollmentId;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "joined_at", nullable = false)
    private LocalDate joinedAt;

    @Column(name = "left_at")
    private LocalDate leftAt;

    @Column(name = "monthly_price", precision = 14, scale = 2)
    private BigDecimal monthlyPrice;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public GroupStudent(GroupStudentId id) {
        this.id = id;
    }

    public boolean isActive() {
        return ACTIVE.equals(status);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof GroupStudent that && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
