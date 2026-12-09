package uz.educentor.learning.grade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One change of a grade (FR-14 change log). {@code oldValue} is empty for the first value.
 */
@Getter
@Setter
@Entity
@Table(name = "grade_history")
public class GradeHistory extends BaseEntity {

    @Column(name = "grade_id", nullable = false, updatable = false)
    private UUID gradeId;

    @Column(name = "old_value", precision = 5, scale = 2, updatable = false)
    private BigDecimal oldValue;

    @Column(name = "new_value", nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal newValue;

    @Column(name = "changed_by", updatable = false)
    private UUID changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;
}
