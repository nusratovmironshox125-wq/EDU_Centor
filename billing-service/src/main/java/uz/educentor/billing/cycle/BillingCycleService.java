package uz.educentor.billing.cycle;

import java.time.YearMonth;

/**
 * Orchestrates charges and payments: the monthly run, the daily status run and reactions to enrollments.
 */
public interface BillingCycleService {

    /** BR-02: charges of every active enrollment for the period; safe to run twice. Returns new charges. */
    int createMonthlyCharges(YearMonth period);

    /** BR-05: daily status update; returns how many charges changed status. */
    int updateStatuses();
}
