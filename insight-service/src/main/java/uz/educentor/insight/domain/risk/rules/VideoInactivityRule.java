package uz.educentor.insight.domain.risk.rules;

import uz.educentor.insight.domain.risk.RiskContext;
import uz.educentor.insight.domain.risk.RiskReason;
import uz.educentor.insight.domain.risk.RiskRule;

import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * No video watched for {@code inactiveDays} days → 10 (by default). Silent in groups where nobody watches
 * videos, since such a group may have none.
 */
public final class VideoInactivityRule implements RiskRule {

    public static final String CODE = "NO_VIDEO_ACTIVITY";

    private final int inactiveDays;
    private final int points;

    public VideoInactivityRule(int inactiveDays, int points) {
        this.inactiveDays = inactiveDays;
        this.points = points;
    }

    @Override
    public Optional<RiskReason> evaluate(RiskContext context) {
        if (!context.groupHasVideos()) {
            return Optional.empty();
        }
        if (context.lastWatchedOn() == null) {
            return Optional.of(new RiskReason(CODE, points, "Has not watched any video"));
        }
        long days = ChronoUnit.DAYS.between(context.lastWatchedOn(), context.today());
        return days >= inactiveDays
                ? Optional.of(new RiskReason(CODE, points, "No video watched for " + days + " days"))
                : Optional.empty();
    }
}
