package uz.educentor.insight.domain.risk;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import uz.educentor.insight.domain.AttendanceCalculator;
import uz.educentor.insight.domain.AttendanceMark;
import uz.educentor.insight.domain.AttendanceStatus;
import uz.educentor.insight.domain.risk.rules.AttendanceRateRule;
import uz.educentor.insight.domain.risk.rules.ConsecutiveAbsenceRule;
import uz.educentor.insight.domain.risk.rules.DebtRule;
import uz.educentor.insight.domain.risk.rules.GradeTrendRule;
import uz.educentor.insight.domain.risk.rules.MissedAssignmentsRule;
import uz.educentor.insight.domain.risk.rules.VideoInactivityRule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static uz.educentor.insight.domain.AttendanceStatus.ABSENT;
import static uz.educentor.insight.domain.AttendanceStatus.LATE;
import static uz.educentor.insight.domain.AttendanceStatus.PRESENT;

/**
 * Every rule of TZ 2.2.1 with the default thresholds.
 */
class RiskRulesTest {

    static final LocalDate TODAY = LocalDate.of(2026, 10, 12);

    static RiskContext context(List<AttendanceMark> attendance, List<BigDecimal> grades, int overdueDays,
                               boolean groupHasVideos, LocalDate lastWatched, int missed) {
        return new RiskContext(TODAY, attendance, grades, overdueDays, groupHasVideos, lastWatched, missed);
    }

    static RiskContext empty() {
        return context(List.of(), List.of(), 0, false, null, 0);
    }

    static List<AttendanceMark> lessons(AttendanceStatus... latestLast) {
        List<AttendanceMark> marks = new ArrayList<>();
        for (int i = 0; i < latestLast.length; i++) {
            marks.add(new AttendanceMark(TODAY.minusDays(latestLast.length - i), latestLast[i]));
        }
        return marks;
    }

    static int points(Optional<RiskReason> reason) {
        return reason.map(RiskReason::points).orElse(0);
    }

    @Nested
    class ConsecutiveAbsences {

        private final RiskRule rule = new ConsecutiveAbsenceRule(new Threshold(2, 15, 3, 30));

        @Test
        void oneAbsence_nothing() {
            assertThat(rule.evaluate(context(lessons(PRESENT, ABSENT), List.of(), 0, false, null, 0))).isEmpty();
        }

        @Test
        void twoInARow_15() {
            assertThat(points(rule.evaluate(context(lessons(ABSENT, PRESENT, ABSENT, ABSENT), List.of(), 0, false,
                    null, 0)))).isEqualTo(15);
        }

        @Test
        void threeOrMore_30() {
            assertThat(points(rule.evaluate(context(lessons(ABSENT, ABSENT, ABSENT, ABSENT), List.of(), 0, false,
                    null, 0)))).isEqualTo(30);
        }

        @Test
        void absencesNotAtTheEnd_nothing() {
            assertThat(rule.evaluate(context(lessons(ABSENT, ABSENT, ABSENT, PRESENT), List.of(), 0, false, null,
                    0))).isEmpty();
        }
    }

    @Nested
    class AttendanceRate {

        private final RiskRule rule = new AttendanceRateRule(30, new Threshold(80, 10, 60, 20),
                new AttendanceCalculator(new BigDecimal("0.5")));

        @Test
        void noLessons_nothing() {
            assertThat(rule.evaluate(empty())).isEmpty();
        }

        @Test
        void exactly80_nothing() {
            assertThat(rule.evaluate(context(lessons(PRESENT, PRESENT, PRESENT, PRESENT, ABSENT), List.of(), 0,
                    false, null, 0))).isEmpty();
        }

        @Test
        void below80_10() {
            // (3 + 0.5) / 5 = 70%
            assertThat(points(rule.evaluate(context(lessons(PRESENT, PRESENT, PRESENT, LATE, ABSENT), List.of(), 0,
                    false, null, 0)))).isEqualTo(10);
        }

        @Test
        void below60_20() {
            assertThat(points(rule.evaluate(context(lessons(PRESENT, ABSENT, ABSENT), List.of(), 0, false, null,
                    0)))).isEqualTo(20);
        }

        @Test
        void onlyLast30DaysCount() {
            List<AttendanceMark> marks = List.of(new AttendanceMark(TODAY.minusDays(40), ABSENT),
                    new AttendanceMark(TODAY.minusDays(35), ABSENT), new AttendanceMark(TODAY.minusDays(3), PRESENT));
            assertThat(rule.evaluate(context(marks, List.of(), 0, false, null, 0))).isEmpty();
        }
    }

    @Nested
    class GradeTrend {

        private final RiskRule rule = new GradeTrendRule(3, new Threshold(10, 15, 20, 25));

        @Test
        void fewerThanSixGrades_nothing() {
            assertThat(rule.evaluate(context(List.of(), grades(90, 90, 90, 50, 50), 0, false, null, 0))).isEmpty();
        }

        @Test
        void dropOf10_15() {
            assertThat(points(rule.evaluate(context(List.of(), grades(80, 80, 80, 70, 70, 70), 0, false, null, 0))))
                    .isEqualTo(15);
        }

        @Test
        void dropOf20_25() {
            assertThat(points(rule.evaluate(context(List.of(), grades(90, 90, 90, 70, 70, 70), 0, false, null, 0))))
                    .isEqualTo(25);
        }

        @Test
        void smallDropOrRise_nothing() {
            assertThat(rule.evaluate(context(List.of(), grades(80, 80, 80, 75, 75, 75), 0, false, null, 0)))
                    .isEmpty();
            assertThat(rule.evaluate(context(List.of(), grades(50, 50, 50, 90, 90, 90), 0, false, null, 0)))
                    .isEmpty();
        }

        private List<BigDecimal> grades(int... values) {
            return java.util.Arrays.stream(values).mapToObj(BigDecimal::valueOf).toList();
        }
    }

    @Nested
    class Debt {

        private final RiskRule rule = new DebtRule(new Threshold(7, 10, 30, 20));

        @Test
        void sevenDays_nothing() {
            assertThat(rule.evaluate(context(List.of(), List.of(), 7, false, null, 0))).isEmpty();
        }

        @Test
        void moreThan7_10() {
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 8, false, null, 0)))).isEqualTo(10);
        }

        @Test
        void moreThan30_20() {
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 31, false, null, 0)))).isEqualTo(20);
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 30, false, null, 0)))).isEqualTo(10);
        }
    }

    @Nested
    class Video {

        private final RiskRule rule = new VideoInactivityRule(14, 10);

        @Test
        void groupWithoutVideos_nothing() {
            assertThat(rule.evaluate(context(List.of(), List.of(), 0, false, null, 0))).isEmpty();
        }

        @Test
        void neverWatched_10() {
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 0, true, null, 0)))).isEqualTo(10);
        }

        @Test
        void fourteenDays_10_thirteen_nothing() {
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 0, true, TODAY.minusDays(14), 0))))
                    .isEqualTo(10);
            assertThat(rule.evaluate(context(List.of(), List.of(), 0, true, TODAY.minusDays(13), 0))).isEmpty();
        }
    }

    @Nested
    class MissedAssignments {

        private final RiskRule rule = new MissedAssignmentsRule(2, 15);

        @Test
        void one_nothing_two_15() {
            assertThat(rule.evaluate(context(List.of(), List.of(), 0, false, null, 1))).isEmpty();
            assertThat(points(rule.evaluate(context(List.of(), List.of(), 0, false, null, 2)))).isEqualTo(15);
        }
    }
}
