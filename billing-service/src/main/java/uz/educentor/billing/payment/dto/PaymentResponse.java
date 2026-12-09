package uz.educentor.billing.payment.dto;

import uz.educentor.billing.payment.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * @param unallocated money kept as credit for future charges
 */
public record PaymentResponse(UUID id, UUID studentId, String studentName, BigDecimal amount, BigDecimal unallocated,
                              PaymentMethod method, Instant paidAt, UUID receivedBy, String note,
                              List<Allocation> allocations) {

    public record Allocation(UUID chargeId, String period, BigDecimal amount) {
    }
}
