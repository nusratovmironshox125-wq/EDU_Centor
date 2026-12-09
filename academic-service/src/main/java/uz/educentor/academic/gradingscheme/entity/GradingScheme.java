package uz.educentor.academic.gradingscheme.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import uz.educentor.common.persistence.AuditableEntity;

/**
 * How a 0-100% result is shown. Thresholds are kept in {@code config} (BR-09).
 */
@Getter
@Setter
@Entity
@Table(name = "grading_schemes")
public class GradingScheme extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 20)
    private GradingSchemeCode code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", nullable = false)
    private JsonNode config;
}
