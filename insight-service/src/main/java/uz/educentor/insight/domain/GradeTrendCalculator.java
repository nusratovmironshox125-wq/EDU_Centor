package uz.educentor.insight.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Average of grades (in percent) and the trend: average of the last {@code window} grades minus the average of
 * the {@code window} grades before them, in percentage points. Negative means the student is falling.
 */
public final class GradeTrendCalculator {

    private GradeTrendCalculator() {
    }

    public static BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return null;
        }
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * @param oldestFirst grades in the order they were given
     * @return null when there are fewer than {@code 2 × window} grades
     */
    public static BigDecimal trend(List<BigDecimal> oldestFirst, int window) {
        if (window <= 0 || oldestFirst.size() < 2 * window) {
            return null;
        }
        int size = oldestFirst.size();
        BigDecimal last = average(oldestFirst.subList(size - window, size));
        BigDecimal before = average(oldestFirst.subList(size - 2 * window, size - window));
        return last.subtract(before);
    }

    /** The last {@code count} grades, oldest first. */
    public static List<BigDecimal> last(List<BigDecimal> oldestFirst, int count) {
        return oldestFirst.subList(Math.max(0, oldestFirst.size() - count), oldestFirst.size());
    }
}
