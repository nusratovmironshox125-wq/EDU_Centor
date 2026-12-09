package uz.educentor.academic.attendance.domain;

import org.junit.jupiter.api.Test;
import uz.educentor.academic.attendance.domain.AttendanceRateCalculator.AttendanceSummary;
import uz.educentor.academic.attendance.entity.AttendanceStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static uz.educentor.academic.attendance.entity.AttendanceStatus.ABSENT;
import static uz.educentor.academic.attendance.entity.AttendanceStatus.LATE;
import static uz.educentor.academic.attendance.entity.AttendanceStatus.PRESENT;

class AttendanceRateCalculatorTest {

    private final AttendanceRateCalculator calculator = new AttendanceRateCalculator(new BigDecimal("0.5"));

    @Test
    void summarize_noLessons_rateIsZero() {
        AttendanceSummary summary = calculator.summarize(List.of());

        assertThat(summary.total()).isZero();
        assertThat(summary.percent()).isEqualByComparingTo("0.00");
    }

    @Test
    void summarize_lateCountsAsHalf() {
        AttendanceSummary summary = calculator.summarize(List.of(PRESENT, PRESENT, LATE, ABSENT));

        assertThat(summary.present()).isEqualTo(2);
        assertThat(summary.late()).isEqualTo(1);
        assertThat(summary.absent()).isEqualTo(1);
        assertThat(summary.percent()).isEqualByComparingTo("62.50");
    }

    @Test
    void summarize_repeatingFraction_roundsHalfUp() {
        AttendanceSummary summary = calculator.summarize(List.of(PRESENT, PRESENT, ABSENT));

        assertThat(summary.percent()).isEqualByComparingTo("66.67");
        assertThat(summary.percent().scale()).isEqualTo(2);
    }

    @Test
    void summarize_allPresent_isHundred() {
        List<AttendanceStatus> marks = List.of(PRESENT, PRESENT, PRESENT);

        assertThat(calculator.summarize(marks).percent()).isEqualByComparingTo("100.00");
    }

    @Test
    void summarize_customLateWeight_isApplied() {
        AttendanceRateCalculator strict = new AttendanceRateCalculator(BigDecimal.ZERO);

        assertThat(strict.summarize(List.of(LATE, PRESENT)).percent()).isEqualByComparingTo("50.00");
    }
}
