package uz.educentor.insight.video.dto;

import java.time.Instant;
import java.util.UUID;

public record VideoCompletedFact(UUID videoId, UUID groupId, UUID studentId, Instant completedAt) {
}
