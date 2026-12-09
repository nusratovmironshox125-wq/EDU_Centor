package uz.educentor.insight.attendance.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.attendance.dto.AttendanceFact;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.domain.AttendanceMark;
import uz.educentor.insight.domain.AttendanceStatus;
import uz.educentor.insight.domain.AttendanceSummary;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AttendanceRepository {

    private static final RowMapper<AttendanceStatsRow> STATS = (rs, row) -> new AttendanceStatsRow(
            rs.getObject("student_id", UUID.class), rs.getObject("group_id", UUID.class), rs.getInt("total"),
            rs.getInt("present"), rs.getInt("late"), rs.getInt("absent"), rs.getInt("consecutive_absent"),
            rs.getBigDecimal("percent"));

    private final NamedParameterJdbcTemplate jdbc;

    /** Inserts the mark or replaces an older one (by event time). */
    public void upsert(AttendanceFact fact, Instant at) {
        jdbc.update("""
                INSERT INTO attendance_records (attendance_id, student_id, group_id, lesson_id, lesson_date, status,
                                                event_at)
                VALUES (:id, :student, :group, :lesson, :date, :status, :at)
                ON CONFLICT (attendance_id) DO UPDATE
                    SET status = EXCLUDED.status, lesson_date = EXCLUDED.lesson_date, event_at = EXCLUDED.event_at
                    WHERE attendance_records.event_at <= EXCLUDED.event_at""",
                new MapSqlParameterSource().addValue("id", fact.attendanceId()).addValue("student", fact.studentId())
                        .addValue("group", fact.groupId()).addValue("lesson", fact.lessonId())
                        .addValue("date", fact.lessonDate()).addValue("status", fact.status())
                        .addValue("at", Timestamp.from(at)));
    }

    public List<AttendanceMark> marks(UUID studentId, UUID groupId) {
        return jdbc.query("""
                        SELECT lesson_date, status FROM attendance_records
                        WHERE student_id = :student AND group_id = :group ORDER BY lesson_date""",
                new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId),
                (rs, row) -> new AttendanceMark(rs.getObject("lesson_date", LocalDate.class),
                        AttendanceStatus.valueOf(rs.getString("status"))));
    }

    public void saveStats(UUID studentId, UUID groupId, AttendanceSummary summary, Instant now) {
        jdbc.update("""
                INSERT INTO attendance_stats (student_id, group_id, total, present, late, absent, consecutive_absent,
                                              percent, updated_at)
                VALUES (:student, :group, :total, :present, :late, :absent, :consecutive, :percent, :now)
                ON CONFLICT (student_id, group_id) DO UPDATE
                    SET total = EXCLUDED.total, present = EXCLUDED.present, late = EXCLUDED.late,
                        absent = EXCLUDED.absent, consecutive_absent = EXCLUDED.consecutive_absent,
                        percent = EXCLUDED.percent, updated_at = EXCLUDED.updated_at""",
                new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId)
                        .addValue("total", summary.total()).addValue("present", summary.present())
                        .addValue("late", summary.late()).addValue("absent", summary.absent())
                        .addValue("consecutive", summary.consecutiveAbsent()).addValue("percent", summary.percent())
                        .addValue("now", Timestamp.from(now)));
    }

    public Optional<AttendanceStatsRow> stats(UUID studentId, UUID groupId) {
        return jdbc.query("SELECT * FROM attendance_stats WHERE student_id = :student AND group_id = :group",
                new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId), STATS)
                .stream().findFirst();
    }

    public List<AttendanceStatsRow> statsOfGroups(Collection<UUID> groupIds) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("SELECT * FROM attendance_stats WHERE group_id IN (:groups)",
                new MapSqlParameterSource("groups", groupIds), STATS);
    }

    /** Totals per student and group for lessons between the dates (inclusive). */
    public List<AttendanceStatsRow> totalsBetween(Collection<UUID> groupIds, LocalDate from, LocalDate to) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("""
                        SELECT student_id, group_id, COUNT(*) AS total,
                               COUNT(*) FILTER (WHERE status = 'PRESENT') AS present,
                               COUNT(*) FILTER (WHERE status = 'LATE') AS late,
                               COUNT(*) FILTER (WHERE status = 'ABSENT') AS absent,
                               0 AS consecutive_absent, NULL::numeric AS percent
                        FROM attendance_records
                        WHERE group_id IN (:groups) AND lesson_date BETWEEN :from AND :to
                        GROUP BY student_id, group_id""",
                new MapSqlParameterSource().addValue("groups", groupIds).addValue("from", from).addValue("to", to),
                STATS);
    }
}
