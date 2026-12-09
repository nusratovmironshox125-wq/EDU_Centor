package uz.educentor.learning.grading.domain;

import java.util.List;

/**
 * {@code FIVE_SCALE}: ≥86 → 5, ≥71 → 4, ≥56 → 3, otherwise 2 (defaults; config may override).
 */
public class FiveScaleScheme extends ThresholdScheme {

    public static final String CODE = "FIVE_SCALE";

    private static final List<Threshold> DEFAULTS = List.of(
            Threshold.of(86, "5"), Threshold.of(71, "4"), Threshold.of(56, "3"), Threshold.of(0, "2"));

    @Override
    public String code() {
        return CODE;
    }

    @Override
    protected List<Threshold> defaultThresholds() {
        return DEFAULTS;
    }
}
