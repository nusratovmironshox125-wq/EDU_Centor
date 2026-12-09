package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.GradeTrendCalculator;
import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;
import uz.educentor.insight.domain.risk.Threshold;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Last {@code window} grades lower than the {@code window} before: by 10 points → 15, by 20 points → 25
 * (by default; grades are in percent, so a point is a percentage point, ADR 0008).
 */
public final class GradeTrendRule implements RiskRule {

    public static final String CODE = "FALLING_GRADES";

    private final int window;
    private final Threshold threshold;

    public GradeTrendRule(int window, Threshold threshold) {
        this.window = window;
        this.threshold = threshold;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        BigDecimal trend = GradeTrendCalculator.trend(context.gradesOldestFirst(), window);
        if (trend == null) {
            return Optional.empty();
        }
        BigDecimal drop = trend.negate();
        int points = drop.compareTo(BigDecimal.valueOf(threshold.highValue())) >= 0 ? threshold.highPoints()
                : drop.compareTo(BigDecimal.valueOf(threshold.warnValue())) >= 0 ? threshold.warnPoints() : 0;
        return points == 0 ? Optional.empty() : Optional.of(new RiskReason(CODE, points,
                "Last " + window + " grades are " + drop.stripTrailingZeros().toPlainString()
                        + " points lower than the " + window + " before"));
    }
}
