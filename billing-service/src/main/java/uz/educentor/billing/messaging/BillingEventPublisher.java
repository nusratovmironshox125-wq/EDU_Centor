package uz.educentor.billing.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.billing.charge.entity.Charge;
import uz.educentor.billing.domain.PaymentStatus;
import uz.educentor.billing.domain.PaymentStatusResolver.Resolution;
import uz.educentor.billing.payment.dto.PaymentResponse;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Publishes {@code edu.billing} events (see docs/events.md). Both are keyed by studentId.
 */
@Component
@RequiredArgsConstructor
public class BillingEventPublisher {

    public static final String PAYMENT_RECEIVED = "payment.received";
    public static final String PAYMENT_STATUS_CHANGED = "payment-status.changed";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void paymentReceived(PaymentResponse payment) {
        var payload = new PaymentPayload(payment.id(), payment.studentId(), payment.amount(), payment.method().name(),
                payment.paidAt(), payment.unallocated(), payment.allocations());
        publisher.publish(new OutboundEvent(Topics.BILLING, payment.studentId().toString(), PAYMENT_RECEIVED, VERSION,
                payment.id(), payload));
    }

    public void paymentStatusChanged(Charge charge, PaymentStatus previous, Resolution current) {
        var payload = new StatusPayload(charge.getId(), charge.getStudentId(), charge.getGroupId(),
                charge.getEnrollmentId(), charge.getPeriod(), current.status().name(),
                previous == null ? null : previous.name(), charge.getAmount(), current.debt(), current.overdueDays(),
                charge.getDueDate());
        publisher.publish(new OutboundEvent(Topics.BILLING, charge.getStudentId().toString(), PAYMENT_STATUS_CHANGED,
                VERSION, charge.getId(), payload));
    }

    public record PaymentPayload(UUID paymentId, UUID studentId, BigDecimal amount, String method, Instant paidAt,
                                 BigDecimal unallocated, List<PaymentResponse.Allocation> allocations) {
    }

    public record StatusPayload(UUID chargeId, UUID studentId, UUID groupId, UUID enrollmentId, String period,
                                String status, String previousStatus, BigDecimal amount, BigDecimal debt,
                                long overdueDays, LocalDate dueDate) {
    }
}
