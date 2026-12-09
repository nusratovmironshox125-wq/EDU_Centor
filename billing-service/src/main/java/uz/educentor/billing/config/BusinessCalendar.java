package uz.educentor.billing.config;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * "Today" in the business time zone (Clock based, fixed in tests).
 */
@FunctionalInterface
public interface BusinessCalendar {

    LocalDate today();

    default YearMonth currentPeriod() {
        return YearMonth.from(today());
    }
}
