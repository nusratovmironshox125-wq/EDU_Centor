package uz.educentor.insight.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static uz.educentor.insight.domain.AttendanceStatus.ABSENT;
import static uz.educentor.insight.domain.AttendanceStatus.LATE;
import static uz.educentor.insight.domain.AttendanceStatus.PRESENT;

class AttendanceCalculatorTest {

    private final AttendanceCalculator calculator = new AttendanceCalculator(new BigDecimal("0.5"));

    @Test
    void percent_lateCountsHalf() {
        // (2 + 0.5 × 1) / 4 × 100
        assertThat(calculator.percent(2, 1, 4)).isEqualByComparingTo("62.50");
        assertThat(calculator.percent(0, 0, 0)).isNull();
    }

    @Test
    void percent_lateWeightIsConfigurable() {
        assertThat(new AttendanceCalculator(BigDecimal.ONE).percent(1, 1, 2)).isEqualByComparingTo("100");
    }

    @Test
    void summarize_countsAndConsecutiveAbsencesFromLatestLesson() {
        List<AttendanceMark> marks = List.of(
                mark(1, ABSENT), mark(2, PRESENT), mark(5, ABSENT), mark(3, LATE), mark(4, ABSENT));

        AttendanceSummary summary = calculator.summarize(marks);

        assertThat(summary.total()).isEqualTo(5);
        assertThat(summary.present()).isEqualTo(1);
        assertThat(summary.late()).isEqualTo(1);
        assertThat(summary.absent()).isEqualTo(3);
        assertThat(summary.consecutiveAbsent()).isEqualTo(2);
        assertThat(summary.percent()).isEqualByComparingTo("30.00");
    }

    private static AttendanceMark mark(int day, AttendanceStatus status) {
        return new AttendanceMark(LocalDate.of(2026, 10, day), status);
    }
}
