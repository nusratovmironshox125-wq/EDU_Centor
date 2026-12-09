package uz.educentor.media.progress.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Teacher view of a video: how many watched and finished it, where viewers drop off (minute buckets) and
 * every active student's progress. Based on the flushed data, at most a minute behind.
 */
public record VideoAnalyticsResponse(UUID videoId, String title, Integer durationSec, int studentsInGroup,
                                     int viewers, int completedCount, BigDecimal averageWatchedPercent,
                                     List<BucketPoint> buckets, List<StudentProgressRow> students) {
}
