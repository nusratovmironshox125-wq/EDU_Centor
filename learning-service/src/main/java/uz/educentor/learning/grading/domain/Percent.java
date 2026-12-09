package uz.educentor.learning.grading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Percent helpers shared by the grading domain.
 */
public final class Percent {

    public static final BigDecimal MIN = BigDecimal.ZERO;
    public static final BigDecimal MAX = BigDecimal.valueOf(100);
    public static final int SCALE = 2;

    private Percent() {
    }

    /** Rounds HALF_UP to 2 places and checks the 0–100 range. */
    public static BigDecimal normalize(BigDecimal value) {
        if (value == null || value.compareTo(MIN) < 0 || value.compareTo(MAX) > 0) {
            throw new IllegalArgumentException("Percent must be between 0 and 100, got " + value);
        }
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** {@code part / whole x 100}, rounded HALF_UP to 2 places. */
    public static BigDecimal of(BigDecimal part, BigDecimal whole) {
        return part.multiply(MAX).divide(whole, SCALE, RoundingMode.HALF_UP);
    }
}
