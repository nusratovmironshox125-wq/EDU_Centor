package uz.educentor.billing.report.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import uz.educentor.billing.domain.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Payment badge of a student for a period. {@code debt} and {@code overdueDays} are left out for teachers
 * (BR-15). {@code status} is empty when no charge exists yet.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StatusRow(UUID studentId, String fullName, UUID groupId, String period, PaymentStatus status,
                        BigDecimal debt, Long overdueDays) {
}
