package uz.educentor.insight.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * BR-07: attendance % = (PRESENT + lateWeight × LATE) / marked lessons × 100.
 */
public final class AttendanceCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal lateWeight;

    public AttendanceCalculator(BigDecimal lateWeight) {
        if (lateWeight.signum() < 0 || lateWeight.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("lateWeight must be between 0 and 1");
        }
        this.lateWeight = lateWeight;
    }

    public BigDecimal percent(int present, int late, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(present).add(lateWeight.multiply(BigDecimal.valueOf(late)))
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    public AttendanceSummary summarize(List<AttendanceMark> marks) {
        int present = count(marks, AttendanceStatus.PRESENT);
        int late = count(marks, AttendanceStatus.LATE);
        int absent = count(marks, AttendanceStatus.ABSENT);
        int total = marks.size();
        return new AttendanceSummary(total, present, late, absent, consecutiveAbsences(marks),
                percent(present, late, total));
    }

    /** Absences in a row, counted back from the latest lesson. */
    public static int consecutiveAbsences(List<AttendanceMark> marks) {
        List<AttendanceMark> latestFirst = marks.stream()
                .sorted(Comparator.comparing(AttendanceMark::lessonDate).reversed()).toList();
        int count = 0;
        for (AttendanceMark mark : latestFirst) {
            if (mark.status() != AttendanceStatus.ABSENT) {
                break;
            }
            count++;
        }
        return count;
    }

    private static int count(List<AttendanceMark> marks, AttendanceStatus status) {
        return (int) marks.stream().filter(m -> m.status() == status).count();
    }
}
