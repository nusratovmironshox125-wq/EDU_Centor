package uz.educentor.billing.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One test per BR-05 status, in the order of the rule.
 */
class PaymentStatusResolverTest {

    private static final BigDecimal AMOUNT = new BigDecimal("600000");
    private static final LocalDate DUE = LocalDate.of(2026, 9, 10);

    private final PaymentStatusResolver resolver = new PaymentStatusResolver();

    @Test
    void frozen_winsOverEverything() {
        var r = resolver.resolve(true, AMOUNT, BigDecimal.ZERO, DUE, DUE.plusDays(40));

        assertThat(r.status()).isEqualTo(PaymentStatus.FROZEN);
        assertThat(r.debt()).isEqualByComparingTo("0");
        assertThat(r.overdueDays()).isZero();
    }

    @Test
    void paid_whenNoDebt_evenAfterDueDate() {
        var r = resolver.resolve(false, AMOUNT, AMOUNT, DUE, DUE.plusDays(5));

        assertThat(r.status()).isEqualTo(PaymentStatus.PAID);
        assertThat(r.overdueDays()).isZero();
    }

    @Test
    void overdue_afterDueDateWithDebt() {
        var r = resolver.resolve(false, AMOUNT, new BigDecimal("100000"), DUE, DUE.plusDays(8));

        assertThat(r.status()).isEqualTo(PaymentStatus.OVERDUE);
        assertThat(r.debt()).isEqualByComparingTo("500000.00");
        assertThat(r.overdueDays()).isEqualTo(8);
    }

    @Test
    void partial_beforeDueDate() {
        var r = resolver.resolve(false, AMOUNT, new BigDecimal("1"), DUE, DUE);

        assertThat(r.status()).isEqualTo(PaymentStatus.PARTIAL);
        assertThat(r.overdueDays()).isZero();
    }

    @Test
    void pending_nothingPaidBeforeDueDate() {
        var r = resolver.resolve(false, AMOUNT, BigDecimal.ZERO, DUE, DUE.minusDays(9));

        assertThat(r.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(r.debt()).isEqualByComparingTo("600000.00");
    }

    @Test
    void zeroAmountCharge_isPaid() {
        assertThat(resolver.resolve(false, BigDecimal.ZERO, BigDecimal.ZERO, DUE, DUE).status())
                .isEqualTo(PaymentStatus.PAID);
    }
}
