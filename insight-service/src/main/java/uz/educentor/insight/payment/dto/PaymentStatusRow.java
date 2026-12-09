package uz.educentor.insight.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentStatusRow(UUID chargeId, UUID studentId, UUID groupId, String period, String status,
                               BigDecimal amount, BigDecimal debt, int overdueDays) {
}
