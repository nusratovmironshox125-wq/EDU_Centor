package uz.educentor.billing.charge.dto;

import uz.educentor.billing.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A charge with its debt and overdue days as of today (BR-05).
 */
public record ChargeResponse(UUID id, UUID enrollmentId, UUID studentId, UUID groupId, String period,
                             BigDecimal baseAmount, BigDecimal discountAmount, BigDecimal amount,
                             BigDecimal paidAmount, BigDecimal debt, LocalDate dueDate, PaymentStatus status,
                             long overdueDays) {
}
