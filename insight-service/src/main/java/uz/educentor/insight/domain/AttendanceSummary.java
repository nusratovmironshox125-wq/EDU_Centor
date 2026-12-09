package uz.educentor.insight.domain;

import java.math.BigDecimal;

/**
 * @param percent BR-07 attendance, null when no lesson was marked yet
 */
public record AttendanceSummary(int total, int present, int late, int absent, int consecutiveAbsent,
                                BigDecimal percent) {
}
