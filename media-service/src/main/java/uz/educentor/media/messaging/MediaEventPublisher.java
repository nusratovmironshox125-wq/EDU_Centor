package uz.educentor.media.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Publishes {@code edu.video} events (see docs/events.md). Keyed by student, so insight sees them in order.
 */
@Component
@RequiredArgsConstructor
public class MediaEventPublisher {

    public static final String VIDEO_WATCHED = "video.watched";
    public static final String VIDEO_COMPLETED = "video.completed";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void videoWatched(UUID progressId, UUID videoId, UUID groupId, UUID studentId, Instant watchedAt,
                             int positionSec, BigDecimal maxWatchedPercent) {
        publisher.publish(new OutboundEvent(Topics.VIDEO, studentId.toString(), VIDEO_WATCHED, VERSION, progressId,
                new WatchedPayload(videoId, groupId, studentId, watchedAt, positionSec, maxWatchedPercent)));
    }

    public void videoCompleted(UUID progressId, UUID videoId, UUID groupId, UUID studentId, Instant completedAt) {
        publisher.publish(new OutboundEvent(Topics.VIDEO, studentId.toString(), VIDEO_COMPLETED, VERSION, progressId,
                new CompletedPayload(videoId, groupId, studentId, completedAt)));
    }

    public record WatchedPayload(UUID videoId, UUID groupId, UUID studentId, Instant watchedAt, int positionSec,
                                 BigDecimal maxWatchedPercent) {
    }

    public record CompletedPayload(UUID videoId, UUID groupId, UUID studentId, Instant completedAt) {
    }
}
