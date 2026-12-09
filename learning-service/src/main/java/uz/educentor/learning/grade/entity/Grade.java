package uz.educentor.learning.grade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.AuditableEntity;
import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "grades")
public class Grade extends AuditableEntity {

    @Column(name = "student_id", nullable = false, updatable = false)
    private UUID studentId;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Enumerated(EnumType.STRING)
    @Column(name = "component", nullable = false, length = 20)
    private GradeComponent component;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, updatable = false, length = 20)
    private GradeSourceType sourceType;

    @Column(name = "source_id", nullable = false, updatable = false)
    private UUID sourceId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "value_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal valuePercent;

    @Column(name = "graded_by")
    private UUID gradedBy;
}
