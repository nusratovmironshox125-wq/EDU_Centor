package uz.educentor.insight.video.dto;

import java.time.Instant;
import java.util.UUID;

public record VideoEngagementRow(UUID studentId, UUID groupId, Instant lastWatchedAt, int completedCount) {
}
