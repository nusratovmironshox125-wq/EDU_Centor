package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;

import java.util.Optional;

/**
 * At least 2 assignments past their deadline without a submission → 15 (by default).
 */
public final class MissedAssignmentsRule implements RiskRule {

    public static final String CODE = "MISSED_ASSIGNMENTS";

    private final int minCount;
    private final int points;

    public MissedAssignmentsRule(int minCount, int points) {
        this.minCount = minCount;
        this.points = points;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        int missed = context.overdueUnsubmitted();
        return missed >= minCount
                ? Optional.of(new RiskReason(CODE, points, missed + " assignments not submitted after the deadline"))
                : Optional.empty();
    }
}
