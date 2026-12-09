package uz.educentor.media.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Watch progress rules of BR-11. The watched share is the furthest position reached divided by the length
 * (ADR 0007); a video is completed from {@code completionPercent} on.
 */
public final class WatchProgress {

    public static final int SECONDS_PER_MINUTE = 60;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal completionPercent;

    public WatchProgress(int completionPercent) {
        if (completionPercent < 1 || completionPercent > 100) {
            throw new IllegalArgumentException("completionPercent must be 1..100");
        }
        this.completionPercent = BigDecimal.valueOf(completionPercent);
    }

    /** Share of the video reached, 0..100 with 2 decimals. Unknown length gives 0. */
    public BigDecimal percent(int furthestPositionSec, Integer durationSec) {
        if (durationSec == null || durationSec <= 0 || furthestPositionSec <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        }
        int position = Math.min(furthestPositionSec, durationSec);
        return BigDecimal.valueOf(position).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(durationSec), 2, RoundingMode.DOWN);
    }

    public boolean isCompleted(BigDecimal percent) {
        return percent.compareTo(completionPercent) >= 0;
    }

    /** Position clamped to the length, when the length is known. */
    public int clamp(int positionSec, Integer durationSec) {
        int position = Math.max(0, positionSec);
        return durationSec == null || durationSec <= 0 ? position : Math.min(position, durationSec);
    }

    /** Index of the minute the position falls into (0 for the first minute). */
    public static int minuteIndex(int positionSec) {
        return Math.max(0, positionSec) / SECONDS_PER_MINUTE;
    }
}
