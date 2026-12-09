package uz.educentor.media.progress.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StudentProgressRow(UUID studentId, String fullName, int lastPositionSec, BigDecimal maxWatchedPercent,
                                 boolean completed, Instant lastWatchedAt) {
}
