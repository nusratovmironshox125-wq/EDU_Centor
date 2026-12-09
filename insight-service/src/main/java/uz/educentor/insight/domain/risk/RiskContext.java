package uz.educentor.insight.domain.risk;

import uz.educentor.insight.domain.AttendanceMark;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Everything the rules know about one student in one group on the day of calculation.
 *
 * @param attendance            all marked lessons
 * @param gradesOldestFirst     grade values in percent, in the order they were given
 * @param maxOverdueDays        largest overdue days of an unpaid charge (0 if none)
 * @param groupHasVideos        whether the group's students watch videos at all (else the video rule is silent)
 * @param lastWatchedOn         day the student last watched a video of the group, null if never
 * @param overdueUnsubmitted    assignments past their deadline with no submission and no grade
 */
public record RiskContext(
        LocalDate today,
        List<AttendanceMark> attendance,
        List<BigDecimal> gradesOldestFirst,
        int maxOverdueDays,
        boolean groupHasVideos,
        LocalDate lastWatchedOn,
        int overdueUnsubmitted
) {

    public RiskContext {
        attendance = List.copyOf(attendance);
        gradesOldestFirst = List.copyOf(gradesOldestFirst);
    }
}
