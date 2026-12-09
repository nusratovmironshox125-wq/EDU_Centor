package uz.educentor.insight.risk.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.domain.risk.RiskAssessment;
import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.risk.dto.RiskRow;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class RiskScoreRepository {

    private static final TypeReference<List<RiskReason>> REASONS = new TypeReference<>() {
    };

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    /** Level of the latest week up to and including {@code week}. */
    public Optional<RiskLevel> levelUpTo(UUID studentId, UUID groupId, LocalDate week) {
        return jdbc.queryForList("""
                        SELECT level FROM risk_scores
                        WHERE student_id = :student AND group_id = :group AND week <= :week
                        ORDER BY week DESC LIMIT 1""",
                new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId)
                        .addValue("week", week), String.class)
                .stream().findFirst().map(RiskLevel::valueOf);
    }

    /** Saves the week's score (a second run in the same week replaces it) and returns its id. */
    public UUID save(UUID studentId, UUID groupId, LocalDate week, RiskAssessment assessment, Instant now) {
        return jdbc.queryForObject("""
                        INSERT INTO risk_scores (id, student_id, group_id, week, score, level, reasons, calculated_at)
                        VALUES (:id, :student, :group, :week, :score, :level, CAST(:reasons AS jsonb), :now)
                        ON CONFLICT (student_id, group_id, week) DO UPDATE
                            SET score = EXCLUDED.score, level = EXCLUDED.level, reasons = EXCLUDED.reasons,
                                calculated_at = EXCLUDED.calculated_at
                        RETURNING id""",
                new MapSqlParameterSource().addValue("id", UUID.randomUUID()).addValue("student", studentId)
                        .addValue("group", groupId).addValue("week", week).addValue("score", assessment.score())
                        .addValue("level", assessment.level().name())
                        .addValue("reasons", json(assessment.reasons())).addValue("now", Timestamp.from(now)),
                UUID.class);
    }

    /** Latest week of every student and group; {@code groupIds} null means every group. */
    public List<RiskRow> latest(Collection<UUID> groupIds) {
        if (groupIds != null && groupIds.isEmpty()) {
            return List.of();
        }
        String filter = groupIds == null ? "" : "WHERE group_id IN (:groups)";
        return jdbc.query("""
                        SELECT DISTINCT ON (student_id, group_id) *
                        FROM risk_scores %s
                        ORDER BY student_id, group_id, week DESC""".formatted(filter),
                new MapSqlParameterSource("groups", groupIds), mapper());
    }

    public List<RiskRow> history(UUID studentId) {
        return jdbc.query("SELECT * FROM risk_scores WHERE student_id = :student ORDER BY week DESC, group_id",
                new MapSqlParameterSource("student", studentId), mapper());
    }

    private RowMapper<RiskRow> mapper() {
        return (rs, row) -> new RiskRow(rs.getObject("id", UUID.class), rs.getObject("student_id", UUID.class), null,
                rs.getObject("group_id", UUID.class), null, rs.getObject("week", LocalDate.class),
                rs.getInt("score"), RiskLevel.valueOf(rs.getString("level")), reasons(rs.getString("reasons")),
                rs.getTimestamp("calculated_at").toInstant());
    }

    private String json(List<RiskReason> reasons) {
        try {
            return objectMapper.writeValueAsString(reasons);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private List<RiskReason> reasons(String json) {
        try {
            return objectMapper.readValue(json, REASONS);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
