package uz.educentor.insight.grade.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.grade.dto.GradeFact;
import uz.educentor.insight.grade.dto.GradeStatsRow;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;

@Repository
@RequiredArgsConstructor
public class GradeRepository {

    private static final TypeReference<List<BigDecimal>> DECIMALS = new TypeReference<>() {
    };

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    /** A changed grade keeps its first time, so the order of grades stays the order they were given. */
    public void upsert(GradeFact fact, Instant at) {
        jdbc.update("""
                INSERT INTO grade_records (grade_id, student_id, group_id, component, source_type, source_id,
                                           value_percent, first_at, event_at)
                VALUES (:id, :student, :group, :component, :sourceType, :sourceId, :value, :at, :at)
                ON CONFLICT (grade_id) DO UPDATE
                    SET value_percent = EXCLUDED.value_percent, event_at = EXCLUDED.event_at
                    WHERE grade_records.event_at <= EXCLUDED.event_at""",
                new MapSqlParameterSource().addValue("id", fact.gradeId()).addValue("student", fact.studentId())
                        .addValue("group", fact.groupId()).addValue("component", fact.component())
                        .addValue("sourceType", fact.sourceType()).addValue("sourceId", fact.sourceId())
                        .addValue("value", fact.valuePercent()).addValue("at", Timestamp.from(at)));
    }

    public List<BigDecimal> valuesOldestFirst(UUID studentId, UUID groupId) {
        return jdbc.queryForList("""
                        SELECT value_percent FROM grade_records
                        WHERE student_id = :student AND group_id = :group ORDER BY first_at, grade_id""",
                params(studentId, groupId), BigDecimal.class);
    }

    public Set<UUID> gradedSources(UUID studentId, UUID groupId, String sourceType) {
        return new HashSet<>(jdbc.queryForList("""
                        SELECT source_id FROM grade_records
                        WHERE student_id = :student AND group_id = :group AND source_type = :type
                          AND source_id IS NOT NULL""",
                params(studentId, groupId).addValue("type", sourceType), UUID.class));
    }

    public void saveStats(GradeStatsRow stats, Instant now) {
        jdbc.update("""
                INSERT INTO grade_stats (student_id, group_id, average, count, last_values, trend, updated_at)
                VALUES (:student, :group, :average, :count, CAST(:lastValues AS jsonb), :trend, :now)
                ON CONFLICT (student_id, group_id) DO UPDATE
                    SET average = EXCLUDED.average, count = EXCLUDED.count, last_values = EXCLUDED.last_values,
                        trend = EXCLUDED.trend, updated_at = EXCLUDED.updated_at""",
                params(stats.studentId(), stats.groupId()).addValue("average", stats.average())
                        .addValue("count", stats.count()).addValue("lastValues", json(stats.lastValues()))
                        .addValue("trend", stats.trend()).addValue("now", Timestamp.from(now)));
    }

    public Optional<GradeStatsRow> stats(UUID studentId, UUID groupId) {
        return jdbc.query("SELECT * FROM grade_stats WHERE student_id = :student AND group_id = :group",
                params(studentId, groupId), statsMapper()).stream().findFirst();
    }

    public List<GradeStatsRow> statsOfGroups(Collection<UUID> groupIds) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("SELECT * FROM grade_stats WHERE group_id IN (:groups)",
                new MapSqlParameterSource("groups", groupIds), statsMapper());
    }

    private RowMapper<GradeStatsRow> statsMapper() {
        return (rs, row) -> new GradeStatsRow(rs.getObject("student_id", UUID.class),
                rs.getObject("group_id", UUID.class), rs.getBigDecimal("average"), rs.getInt("count"),
                decimals(rs.getString("last_values")), rs.getBigDecimal("trend"));
    }

    private String json(List<BigDecimal> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private List<BigDecimal> decimals(String json) {
        try {
            return objectMapper.readValue(json, DECIMALS);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static MapSqlParameterSource params(UUID studentId, UUID groupId) {
        return new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId);
    }
}
