package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.AttendanceCalculator;
import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;
import uz.educentor.insight.domain.risk.Threshold;

import java.util.Optional;

/**
 * Missed lessons in a row: 2 → 15, 3 or more → 30 (by default).
 */
public final class ConsecutiveAbsenceRule implements RiskRule {

    public static final String CODE = "CONSECUTIVE_ABSENCES";

    private final Threshold threshold;

    public ConsecutiveAbsenceRule(Threshold threshold) {
        this.threshold = threshold;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        int absences = AttendanceCalculator.consecutiveAbsences(context.attendance());
        int points = absences >= threshold.highValue() ? threshold.highPoints()
                : absences >= threshold.warnValue() ? threshold.warnPoints() : 0;
        return points == 0 ? Optional.empty()
                : Optional.of(new RiskReason(CODE, points, absences + " lessons missed in a row"));
    }
}
