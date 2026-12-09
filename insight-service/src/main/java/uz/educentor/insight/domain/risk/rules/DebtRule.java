package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;
import uz.educentor.insight.domain.risk.Threshold;

import java.util.Optional;

/**
 * Debt overdue for more than 7 days → 10, more than 30 days → 20 (by default).
 */
public final class DebtRule implements RiskRule {

    public static final String CODE = "OVERDUE_DEBT";

    private final Threshold threshold;

    public DebtRule(Threshold threshold) {
        this.threshold = threshold;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        int days = context.maxOverdueDays();
        int points = days > threshold.highValue() ? threshold.highPoints()
                : days > threshold.warnValue() ? threshold.warnPoints() : 0;
        return points == 0 ? Optional.empty()
                : Optional.of(new RiskReason(CODE, points, "Payment overdue by " + days + " days"));
    }
}
