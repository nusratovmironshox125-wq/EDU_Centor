package uz.educentor.billing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * BR-03: amount = monthly price x (1 - discount %). A student who joined during the month pays only for the
 * days left in it (the joining day included). Pure domain code.
 */
public final class ChargeCalculator {

    private static final int RATIO_SCALE = 10;

    public ChargeAmount calculate(BigDecimal monthlyPrice, BigDecimal discountPercent, YearMonth period,
                                  LocalDate joinedAt) {
        if (monthlyPrice.signum() < 0) {
            throw new IllegalArgumentException("Monthly price can not be negative");
        }
        BigDecimal base = Money.of(monthlyPrice.multiply(activeShare(period, joinedAt)));
        BigDecimal percent = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (percent.signum() < 0 || percent.compareTo(Money.HUNDRED) > 0) {
            throw new IllegalArgumentException("Discount must be between 0 and 100 percent");
        }
        BigDecimal discount = Money.of(base.multiply(percent).divide(Money.HUNDRED, RATIO_SCALE, RoundingMode.HALF_UP));
        return new ChargeAmount(base, discount, base.subtract(discount));
    }

    private static BigDecimal activeShare(YearMonth period, LocalDate joinedAt) {
        if (joinedAt == null || !YearMonth.from(joinedAt).equals(period) || joinedAt.getDayOfMonth() == 1) {
            return BigDecimal.ONE;
        }
        int days = period.lengthOfMonth();
        int activeDays = days - joinedAt.getDayOfMonth() + 1;
        return BigDecimal.valueOf(activeDays).divide(BigDecimal.valueOf(days), RATIO_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * @param base     price for the charged days, before discount
     * @param discount discount in money
     * @param amount   what the student owes for the period
     */
    public record ChargeAmount(BigDecimal base, BigDecimal discount, BigDecimal amount) {
    }
}
