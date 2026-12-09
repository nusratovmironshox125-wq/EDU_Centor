package uz.educentor.learning.grading.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static uz.educentor.learning.grading.domain.GradeComponent.ASSIGNMENT;
import static uz.educentor.learning.grading.domain.GradeComponent.EXAM;
import static uz.educentor.learning.grading.domain.GradeComponent.QUIZ;

class FinalGradeCalculatorTest {

    private static final Map<GradeComponent, BigDecimal> WEIGHTS = Map.of(
            ASSIGNMENT, BigDecimal.valueOf(40), EXAM, BigDecimal.valueOf(40), QUIZ, BigDecimal.valueOf(20));

    private final FinalGradeCalculator calculator = new FinalGradeCalculator();

    @Test
    void calculate_allComponents_weightedAverageOfAverages() {
        var result = calculator.calculate(Map.of(
                ASSIGNMENT, List.of(pct("80"), pct("90")),
                EXAM, List.of(pct("70")),
                QUIZ, List.of(pct("100"))), WEIGHTS);

        // 85 * 0.4 + 70 * 0.4 + 100 * 0.2 = 82
        assertThat(result.componentAverages().get(ASSIGNMENT)).isEqualByComparingTo("85.00");
        assertThat(result.percent()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("82.00"));
    }

    @Test
    void calculate_missingComponent_weightsNormalized() {
        var result = calculator.calculate(Map.of(ASSIGNMENT, List.of(pct("80")), QUIZ, List.of(pct("50"))), WEIGHTS);

        // (80 * 40 + 50 * 20) / 60 = 70
        assertThat(result.percent()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("70.00"));
        assertThat(result.componentAverages()).doesNotContainKey(EXAM);
    }

    @Test
    void calculate_nothingGraded_isEmpty() {
        assertThat(calculator.calculate(Map.of(), WEIGHTS).percent()).isEmpty();
    }

    @Test
    void calculate_componentWithoutWeight_ignored() {
        var result = calculator.calculate(Map.of(EXAM, List.of(pct("10")), ASSIGNMENT, List.of(pct("90"))),
                Map.of(ASSIGNMENT, BigDecimal.valueOf(100)));

        assertThat(result.percent()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("90.00"));
        assertThat(result.componentAverages()).containsKey(EXAM);
    }

    @Test
    void calculate_roundsHalfUp() {
        var result = calculator.calculate(Map.of(ASSIGNMENT, List.of(pct("66.66"), pct("66.67"), pct("66.67"))),
                WEIGHTS);

        assertThat(result.percent()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("66.67"));
    }

    private static BigDecimal pct(String value) {
        return new BigDecimal(value);
    }
}
