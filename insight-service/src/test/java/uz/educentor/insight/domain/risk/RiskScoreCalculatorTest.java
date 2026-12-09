package uz.educentor.insight.domain.risk;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RiskScoreCalculatorTest {

    private static RiskRule fixed(String code, int points) {
        return context -> Optional.of(new RiskReason(code, points, code));
    }

    private static final RiskRule SILENT = context -> Optional.empty();

    @Test
    void sumsPointsAndKeepsReasons() {
        RiskAssessment assessment = new RiskScoreCalculator(List.of(fixed("A", 15), SILENT, fixed("B", 20)), 30, 60)
                .assess(RiskRulesTest.empty());

        assertThat(assessment.score()).isEqualTo(35);
        assertThat(assessment.level()).isEqualTo(RiskLevel.YELLOW);
        assertThat(assessment.reasons()).extracting(RiskReason::code).containsExactly("A", "B");
    }

    @Test
    void scoreIsCappedAt100() {
        RiskAssessment assessment = new RiskScoreCalculator(
                List.of(fixed("A", 30), fixed("B", 30), fixed("C", 25), fixed("D", 20)), 30, 60)
                .assess(RiskRulesTest.empty());
        assertThat(assessment.score()).isEqualTo(100);
        assertThat(assessment.level()).isEqualTo(RiskLevel.RED);
    }

    @Test
    void levelBoundaries() {
        RiskScoreCalculator calculator = new RiskScoreCalculator(List.of(), 30, 60);
        assertThat(calculator.level(0)).isEqualTo(RiskLevel.GREEN);
        assertThat(calculator.level(29)).isEqualTo(RiskLevel.GREEN);
        assertThat(calculator.level(30)).isEqualTo(RiskLevel.YELLOW);
        assertThat(calculator.level(59)).isEqualTo(RiskLevel.YELLOW);
        assertThat(calculator.level(60)).isEqualTo(RiskLevel.RED);
    }
}
