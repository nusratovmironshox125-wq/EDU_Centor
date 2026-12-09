package uz.educentor.academic.course.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import uz.educentor.academic.gradingscheme.entity.GradingScheme;
import uz.educentor.academic.subject.entity.Subject;
import uz.educentor.common.persistence.AuditableEntity;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Getter
@Setter
@Entity
@Table(name = "courses")
public class Course extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grading_scheme_id", nullable = false)
    private GradingScheme gradingScheme;

    /** Component weights in percent, summing to 100. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "weights", nullable = false)
    private Map<GradeComponent, BigDecimal> weights = new EnumMap<>(GradeComponent.class);

    @Column(name = "monthly_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyPrice;
}
