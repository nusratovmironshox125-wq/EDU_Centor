package uz.educentor.media.progress.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.media.progress.dto.BucketPoint;

import java.util.List;
import java.util.UUID;

/**
 * Viewers per minute. A student is counted once per minute of a video, however often it is rewatched.
 * Tables are found through the connection's schema (hikari.schema = media).
 */
@Repository
@RequiredArgsConstructor
public class WatchBucketRepository {

    private final NamedParameterJdbcTemplate jdbc;

    /** Counts the student for the minute, unless already counted. Returns whether the student was new there. */
    public boolean countViewer(UUID videoId, UUID studentId, int minuteIndex) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("video", videoId).addValue("student", studentId).addValue("minute", minuteIndex);
        int inserted = jdbc.update("""
                INSERT INTO video_minute_views (video_id, student_id, minute_index)
                VALUES (:video, :student, :minute)
                ON CONFLICT DO NOTHING""", params);
        if (inserted == 0) {
            return false;
        }
        jdbc.update("""
                INSERT INTO video_watch_buckets (video_id, minute_index, viewers)
                VALUES (:video, :minute, 1)
                ON CONFLICT (video_id, minute_index) DO UPDATE SET viewers = video_watch_buckets.viewers + 1""",
                params);
        return true;
    }

    public List<BucketPoint> buckets(UUID videoId) {
        return jdbc.query("""
                        SELECT minute_index, viewers FROM video_watch_buckets
                        WHERE video_id = :video ORDER BY minute_index""",
                new MapSqlParameterSource("video", videoId),
                (rs, row) -> new BucketPoint(rs.getInt("minute_index"), rs.getInt("viewers")));
    }
}
