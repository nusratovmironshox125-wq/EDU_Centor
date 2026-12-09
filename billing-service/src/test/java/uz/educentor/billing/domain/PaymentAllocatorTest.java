package uz.educentor.billing.domain;

import org.junit.jupiter.api.Test;
import uz.educentor.billing.domain.PaymentAllocator.Allocation;
import uz.educentor.billing.domain.PaymentAllocator.OpenCharge;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentAllocatorTest {

    private final PaymentAllocator allocator = new PaymentAllocator();
    private final UUID september = UUID.randomUUID();
    private final UUID october = UUID.randomUUID();
    private final UUID november = UUID.randomUUID();

    @Test
    void allocate_oldestFirst_evenWhenGivenOutOfOrder() {
        var plan = allocator.allocate(new BigDecimal("900000"), List.of(
                new OpenCharge(november, "2026-11", new BigDecimal("600000")),
                new OpenCharge(september, "2026-09", new BigDecimal("600000")),
                new OpenCharge(october, "2026-10", new BigDecimal("600000"))));

        assertThat(plan.allocations()).containsExactly(
                new Allocation(september, new BigDecimal("600000.00")),
                new Allocation(october, new BigDecimal("300000.00")));
        assertThat(plan.remaining()).isEqualByComparingTo("0");
    }

    @Test
    void allocate_partlyPaidCharge_onlyItsDebt() {
        var plan = allocator.allocate(new BigDecimal("100000"), List.of(
                new OpenCharge(september, "2026-09", new BigDecimal("50000"))));

        assertThat(plan.allocations()).containsExactly(new Allocation(september, new BigDecimal("50000.00")));
        assertThat(plan.remaining()).isEqualByComparingTo("50000.00");
    }

    @Test
    void allocate_noCharges_everythingIsCredit() {
        var plan = allocator.allocate(new BigDecimal("250000.50"), List.of());

        assertThat(plan.allocations()).isEmpty();
        assertThat(plan.remaining()).isEqualByComparingTo("250000.50");
    }

    @Test
    void allocate_skipsChargesWithoutDebt() {
        var plan = allocator.allocate(new BigDecimal("10"), List.of(
                new OpenCharge(september, "2026-09", BigDecimal.ZERO),
                new OpenCharge(october, "2026-10", new BigDecimal("5"))));

        assertThat(plan.allocations()).containsExactly(new Allocation(october, new BigDecimal("5.00")));
    }
}
