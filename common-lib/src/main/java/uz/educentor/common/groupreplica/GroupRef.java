package uz.educentor.common.groupreplica;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Local copy of an academic-service group, filled from {@code edu.group} events.
 */
@Getter
@Setter
@Entity
@Table(name = "group_refs")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupRef {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "course_name", nullable = false, length = 150)
    private String courseName;

    @Column(name = "teacher_id", nullable = false)
    private UUID teacherId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "scheme_code", nullable = false, length = 20)
    private String schemeCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scheme_config", nullable = false)
    private JsonNode schemeConfig;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "weights", nullable = false)
    private Map<String, BigDecimal> weights = new HashMap<>();

    @Column(name = "monthly_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyPrice;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public GroupRef(UUID id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof GroupRef that && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
