package uz.educentor.billing.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * BR-04: a payment closes the oldest unpaid charges first (FIFO). Pure domain code.
 */
public final class PaymentAllocator {

    public AllocationPlan allocate(BigDecimal amount, List<OpenCharge> charges) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount can not be negative");
        }
        List<Allocation> allocations = new ArrayList<>();
        BigDecimal left = Money.of(amount);
        List<OpenCharge> ordered = charges.stream()
                .sorted(Comparator.comparing(OpenCharge::period).thenComparing(OpenCharge::chargeId))
                .toList();
        for (OpenCharge charge : ordered) {
            if (left.signum() == 0) {
                break;
            }
            if (charge.debt().signum() <= 0) {
                continue;
            }
            BigDecimal part = Money.of(Money.min(left, charge.debt()));
            allocations.add(new Allocation(charge.chargeId(), part));
            left = left.subtract(part);
        }
        return new AllocationPlan(List.copyOf(allocations), left);
    }

    /**
     * @param period {@code YYYY-MM}; sorts in time order as text
     */
    public record OpenCharge(UUID chargeId, String period, BigDecimal debt) {
    }

    public record Allocation(UUID chargeId, BigDecimal amount) {
    }

    /**
     * @param remaining money left after all open charges are closed (kept as credit)
     */
    public record AllocationPlan(List<Allocation> allocations, BigDecimal remaining) {
    }
}
