package uz.educentor.insight.video.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.video.dto.VideoEngagementRow;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class VideoEngagementRepository {

    private static final RowMapper<VideoEngagementRow> ROW = (rs, row) -> {
        Timestamp last = rs.getTimestamp("last_watched_at");
        return new VideoEngagementRow(rs.getObject("student_id", UUID.class), rs.getObject("group_id", UUID.class),
                last == null ? null : last.toInstant(), rs.getInt("completed_count"));
    };

    private final NamedParameterJdbcTemplate jdbc;

    public void watched(UUID studentId, UUID groupId, Instant at) {
        jdbc.update("""
                INSERT INTO video_engagement (student_id, group_id, last_watched_at, completed_count)
                VALUES (:student, :group, :at, 0)
                ON CONFLICT (student_id, group_id) DO UPDATE
                    SET last_watched_at = GREATEST(video_engagement.last_watched_at, EXCLUDED.last_watched_at)""",
                params(studentId, groupId).addValue("at", Timestamp.from(at)));
    }

    /** Counts a video once per student and stores the number of completed videos of the student in the group. */
    public void completed(UUID videoId, UUID studentId, UUID groupId, Instant at) {
        MapSqlParameterSource params = params(studentId, groupId).addValue("video", videoId)
                .addValue("at", Timestamp.from(at));
        jdbc.update("""
                INSERT INTO video_completions (video_id, student_id, group_id, completed_at)
                VALUES (:video, :student, :group, :at) ON CONFLICT DO NOTHING""", params);
        jdbc.update("""
                INSERT INTO video_engagement (student_id, group_id, last_watched_at, completed_count)
                VALUES (:student, :group, :at,
                        (SELECT COUNT(*) FROM video_completions WHERE student_id = :student AND group_id = :group))
                ON CONFLICT (student_id, group_id) DO UPDATE
                    SET completed_count = EXCLUDED.completed_count,
                        last_watched_at = GREATEST(video_engagement.last_watched_at, EXCLUDED.last_watched_at)""",
                params);
    }

    public List<VideoEngagementRow> ofGroups(Collection<UUID> groupIds) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("SELECT * FROM video_engagement WHERE group_id IN (:groups)",
                new MapSqlParameterSource("groups", groupIds), ROW);
    }

    public boolean groupHasActivity(UUID groupId) {
        Boolean exists = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM video_engagement WHERE group_id = :group)",
                new MapSqlParameterSource("group", groupId), Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    private static MapSqlParameterSource params(UUID studentId, UUID groupId) {
        return new MapSqlParameterSource().addValue("student", studentId).addValue("group", groupId);
    }
}
