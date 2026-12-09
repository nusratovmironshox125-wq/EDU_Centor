package uz.educentor.insight.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code payment-status.changed} payload.
 */
public record PaymentStatusFact(UUID chargeId, UUID studentId, UUID groupId, UUID enrollmentId, String period,
                                String status, String previousStatus, BigDecimal amount, BigDecimal debt,
                                int overdueDays, LocalDate dueDate) {
}
