package uz.educentor.billing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * BR-05: debt = amount - paid; status in this order: FROZEN, PAID (no debt), OVERDUE (past due date with debt),
 * PARTIAL (something paid), PENDING. Overdue days = today - due date. Pure domain code.
 */
public final class PaymentStatusResolver {

    public Resolution resolve(boolean frozen, BigDecimal amount, BigDecimal paid, LocalDate dueDate,
                              LocalDate today) {
        BigDecimal debt = Money.of(amount.subtract(paid).max(BigDecimal.ZERO));
        long overdueDays = Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
        PaymentStatus status;
        if (frozen) {
            status = PaymentStatus.FROZEN;
            debt = Money.ZERO;
            overdueDays = 0;
        } else if (debt.signum() == 0) {
            status = PaymentStatus.PAID;
            overdueDays = 0;
        } else if (today.isAfter(dueDate)) {
            status = PaymentStatus.OVERDUE;
        } else if (paid.signum() > 0) {
            status = PaymentStatus.PARTIAL;
        } else {
            status = PaymentStatus.PENDING;
        }
        return new Resolution(status, debt, status == PaymentStatus.OVERDUE ? overdueDays : 0);
    }

    public record Resolution(PaymentStatus status, BigDecimal debt, long overdueDays) {
    }
}
