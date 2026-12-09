package uz.educentor.learning.grading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * BR-08: average every component in percent, then add them by weight. Components without grades (or without
 * weight) are left out and the remaining weights are normalized again. Pure domain code.
 */
public final class FinalGradeCalculator {

    private static final int WORK_SCALE = 6;

    public FinalGrade calculate(Map<GradeComponent, ? extends Collection<BigDecimal>> percents,
                                Map<GradeComponent, BigDecimal> weights) {
        Map<GradeComponent, BigDecimal> averages = new EnumMap<>(GradeComponent.class);
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal usedWeight = BigDecimal.ZERO;
        for (var entry : percents.entrySet()) {
            Collection<BigDecimal> values = entry.getValue();
            if (values == null || values.isEmpty()) {
                continue;
            }
            BigDecimal average = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(values.size()), WORK_SCALE, RoundingMode.HALF_UP);
            averages.put(entry.getKey(), average.setScale(Percent.SCALE, RoundingMode.HALF_UP));
            BigDecimal weight = weights.getOrDefault(entry.getKey(), BigDecimal.ZERO);
            if (weight.signum() > 0) {
                weighted = weighted.add(average.multiply(weight));
                usedWeight = usedWeight.add(weight);
            }
        }
        Optional<BigDecimal> total = usedWeight.signum() == 0
                ? Optional.empty()
                : Optional.of(weighted.divide(usedWeight, Percent.SCALE, RoundingMode.HALF_UP));
        return new FinalGrade(averages, total);
    }

    /**
     * @param componentAverages average percent per component that has grades
     * @param percent           final percent, empty when nothing weighted is graded yet
     */
    public record FinalGrade(Map<GradeComponent, BigDecimal> componentAverages, Optional<BigDecimal> percent) {
    }
}
