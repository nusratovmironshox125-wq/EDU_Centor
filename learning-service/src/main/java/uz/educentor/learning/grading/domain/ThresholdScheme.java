package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Base for schemes defined by a descending list of {@code {"min": number, "grade": string}} thresholds
 * in {@code config.thresholds}.
 */
public abstract class ThresholdScheme implements GradingScheme {

    private static final String THRESHOLDS = "thresholds";
    private static final String MIN = "min";
    private static final String GRADE = "grade";

    protected abstract List<Threshold> defaultThresholds();

    @Override
    public GradeResult convert(BigDecimal percent, JsonNode config) {
        BigDecimal value = Percent.normalize(percent);
        List<Threshold> thresholds = thresholds(config);
        String display = thresholds.stream()
                .filter(t -> value.compareTo(t.min()) >= 0)
                .findFirst()
                .orElse(thresholds.getLast())
                .grade();
        return new GradeResult(code(), value, display);
    }

    private List<Threshold> thresholds(JsonNode config) {
        List<Threshold> result = new ArrayList<>();
        if (config != null && config.path(THRESHOLDS).isArray()) {
            for (JsonNode node : config.get(THRESHOLDS)) {
                if (node.hasNonNull(MIN) && node.hasNonNull(GRADE)) {
                    result.add(new Threshold(node.get(MIN).decimalValue(), node.get(GRADE).asText()));
                }
            }
        }
        if (result.isEmpty()) {
            result.addAll(defaultThresholds());
        }
        result.sort(Comparator.comparing(Threshold::min).reversed());
        return result;
    }

    public record Threshold(BigDecimal min, String grade) {

        public static Threshold of(int min, String grade) {
            return new Threshold(BigDecimal.valueOf(min), grade);
        }
    }
}
