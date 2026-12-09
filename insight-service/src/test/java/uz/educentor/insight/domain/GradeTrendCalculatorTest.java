package uz.educentor.insight.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GradeTrendCalculatorTest {

    @Test
    void trend_lastThreeMinusThreeBefore() {
        List<BigDecimal> values = decimals(90, 80, 70, 60, 60, 60);
        assertThat(GradeTrendCalculator.trend(values, 3)).isEqualByComparingTo("-20");
        assertThat(GradeTrendCalculator.trend(decimals(50, 50, 50, 70, 80, 90, 100), 3)).isEqualByComparingTo("33.33");
    }

    @Test
    void trend_needsTwoWindows() {
        assertThat(GradeTrendCalculator.trend(decimals(90, 80, 70, 60, 50), 3)).isNull();
    }

    @Test
    void averageAndLast() {
        assertThat(GradeTrendCalculator.average(decimals(80, 85, 90))).isEqualByComparingTo("85");
        assertThat(GradeTrendCalculator.average(List.of())).isNull();
        assertThat(GradeTrendCalculator.last(decimals(1, 2, 3, 4), 2)).containsExactly(BigDecimal.valueOf(3),
                BigDecimal.valueOf(4));
    }

    static List<BigDecimal> decimals(int... values) {
        return java.util.Arrays.stream(values).mapToObj(BigDecimal::valueOf).toList();
    }
}
