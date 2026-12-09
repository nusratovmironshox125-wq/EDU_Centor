package uz.educentor.learning.grading.domain;

import java.util.List;

/**
 * {@code CEFR}: levels from the scheme config; defaults match the academic-service seed.
 */
public class CefrScheme extends ThresholdScheme {

    public static final String CODE = "CEFR";

    private static final List<Threshold> DEFAULTS = List.of(
            Threshold.of(90, "C2"), Threshold.of(80, "C1"), Threshold.of(70, "B2"),
            Threshold.of(60, "B1"), Threshold.of(45, "A2"), Threshold.of(0, "A1"));

    @Override
    public String code() {
        return CODE;
    }

    @Override
    protected List<Threshold> defaultThresholds() {
        return DEFAULTS;
    }
}
