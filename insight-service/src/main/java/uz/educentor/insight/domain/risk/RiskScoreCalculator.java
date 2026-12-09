package uz.educentor.insight.domain.risk;

import java.util.List;
import java.util.Optional;

/**
 * Sums the points of all rules, caps the score at 100 and picks the level (BR-10).
 */
public final class RiskScoreCalculator {

    public static final int MAX_SCORE = 100;

    private final List<RiskRule> rules;
    private final int yellowFrom;
    private final int redFrom;

    public RiskScoreCalculator(List<RiskRule> rules, int yellowFrom, int redFrom) {
        if (yellowFrom <= 0 || redFrom <= yellowFrom || redFrom > MAX_SCORE) {
            throw new IllegalArgumentException("Need 0 < yellowFrom < redFrom <= 100");
        }
        this.rules = List.copyOf(rules);
        this.yellowFrom = yellowFrom;
        this.redFrom = redFrom;
    }

    public RiskAssessment assess(RiskContext context) {
        List<RiskReason> reasons = rules.stream().map(rule -> rule.evaluate(context))
                .flatMap(Optional::stream).toList();
        int score = Math.min(MAX_SCORE, reasons.stream().mapToInt(RiskReason::points).sum());
        return new RiskAssessment(score, level(score), reasons);
    }

    public RiskLevel level(int score) {
        if (score >= redFrom) {
            return RiskLevel.RED;
        }
        return score >= yellowFrom ? RiskLevel.YELLOW : RiskLevel.GREEN;
    }
}
