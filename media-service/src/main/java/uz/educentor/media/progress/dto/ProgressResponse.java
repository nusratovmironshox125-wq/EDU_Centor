package uz.educentor.media.progress.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProgressResponse(UUID videoId, int positionSec, BigDecimal watchedPercent, boolean completed) {
}
