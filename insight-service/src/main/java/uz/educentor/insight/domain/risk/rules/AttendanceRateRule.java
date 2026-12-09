package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.AttendanceCalculator;
import uz.educentor.insight.domain.AttendanceMark;
import uz.educentor.insight.domain.AttendanceSummary;
import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;
import uz.educentor.insight.domain.risk.Threshold;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Attendance of the last {@code windowDays} days: below 80% → 10, below 60% → 20 (by default).
 * Threshold values are "below" percents; the high value is the lower one.
 */
public final class AttendanceRateRule implements RiskRule {

    public static final String CODE = "LOW_ATTENDANCE";

    private final int windowDays;
    private final Threshold threshold;
    private final AttendanceCalculator calculator;

    public AttendanceRateRule(int windowDays, Threshold threshold, AttendanceCalculator calculator) {
        this.windowDays = windowDays;
        this.threshold = threshold;
        this.calculator = calculator;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        LocalDate from = context.today().minusDays(windowDays);
        List<AttendanceMark> recent = context.attendance().stream()
                .filter(m -> m.lessonDate().isAfter(from) && !m.lessonDate().isAfter(context.today()))
                .toList();
        AttendanceSummary summary = calculator.summarize(recent);
        if (summary.percent() == null) {
            return Optional.empty();
        }
        BigDecimal percent = summary.percent();
        int points = percent.compareTo(BigDecimal.valueOf(threshold.highValue())) < 0 ? threshold.highPoints()
                : percent.compareTo(BigDecimal.valueOf(threshold.warnValue())) < 0 ? threshold.warnPoints() : 0;
        return points == 0 ? Optional.empty() : Optional.of(new RiskReason(CODE, points,
                "Attendance " + percent.stripTrailingZeros().toPlainString() + "% in the last " + windowDays
                        + " days"));
    }
}
