package uz.educentor.academic.attendance.domain;

import uz.educentor.academic.attendance.entity.AttendanceStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * BR-07: rate = (PRESENT + lateWeight x LATE) / lessons x 100, rounded HALF_UP to 2 places.
 * Pure domain code, no Spring.
 */
public final class AttendanceRateCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 2;
    private static final int DIVISION_SCALE = 10;

    private final BigDecimal lateWeight;

    public AttendanceRateCalculator(BigDecimal lateWeight) {
        this.lateWeight = lateWeight;
    }

    public AttendanceSummary summarize(Collection<AttendanceStatus> marks) {
        long present = marks.stream().filter(AttendanceStatus.PRESENT::equals).count();
        long late = marks.stream().filter(AttendanceStatus.LATE::equals).count();
        long absent = marks.stream().filter(AttendanceStatus.ABSENT::equals).count();
        long total = marks.size();
        return new AttendanceSummary(total, present, late, absent, rate(present, late, total));
    }

    BigDecimal rate(long present, long late, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal attended = BigDecimal.valueOf(present).add(lateWeight.multiply(BigDecimal.valueOf(late)));
        return attended.divide(BigDecimal.valueOf(total), DIVISION_SCALE, RoundingMode.HALF_UP)
                .multiply(HUNDRED)
                .setScale(SCALE, RoundingMode.HALF_UP);
    }

    public record AttendanceSummary(long total, long present, long late, long absent, BigDecimal percent) {
    }
}
