package uz.educentor.insight.video.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VideoWatchedFact(UUID videoId, UUID groupId, UUID studentId, Instant watchedAt, int positionSec,
                               BigDecimal maxWatchedPercent) {
}
