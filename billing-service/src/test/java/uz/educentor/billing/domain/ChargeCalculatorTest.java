package uz.educentor.billing.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChargeCalculatorTest {

    private static final BigDecimal PRICE = new BigDecimal("600000.00");
    private static final YearMonth SEPTEMBER = YearMonth.of(2026, 9);

    private final ChargeCalculator calculator = new ChargeCalculator();

    @Test
    void fullMonth_noDiscount() {
        var amount = calculator.calculate(PRICE, BigDecimal.ZERO, SEPTEMBER, LocalDate.of(2026, 8, 20));

        assertThat(amount.base()).isEqualByComparingTo("600000.00");
        assertThat(amount.discount()).isEqualByComparingTo("0.00");
        assertThat(amount.amount()).isEqualByComparingTo("600000.00");
    }

    @Test
    void joinedMidMonth_paysRemainingDaysOnly() {
        // September has 30 days; joining on the 16th leaves 15 days
        var amount = calculator.calculate(PRICE, null, SEPTEMBER, LocalDate.of(2026, 9, 16));

        assertThat(amount.amount()).isEqualByComparingTo("300000.00");
    }

    @Test
    void joinedOnFirstDay_paysFullMonth() {
        assertThat(calculator.calculate(PRICE, null, SEPTEMBER, LocalDate.of(2026, 9, 1)).amount())
                .isEqualByComparingTo("600000.00");
    }

    @Test
    void proportionalWithDiscount_roundsHalfUp() {
        // 31-day October, joined on the 10th: 22 days -> 500000 * 22 / 31 = 354838.709... -> 354838.71
        var amount = calculator.calculate(new BigDecimal("500000"), new BigDecimal("15"), YearMonth.of(2026, 10),
                LocalDate.of(2026, 10, 10));

        assertThat(amount.base()).isEqualByComparingTo("354838.71");
        assertThat(amount.discount()).isEqualByComparingTo("53225.81");
        assertThat(amount.amount()).isEqualByComparingTo("301612.90");
        assertThat(amount.amount().scale()).isEqualTo(2);
    }

    @Test
    void fullDiscount_isFree() {
        assertThat(calculator.calculate(PRICE, BigDecimal.valueOf(100), SEPTEMBER, null).amount())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void invalidInput_rejected() {
        assertThatThrownBy(() -> calculator.calculate(PRICE, BigDecimal.valueOf(101), SEPTEMBER, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("-1"), null, SEPTEMBER, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
