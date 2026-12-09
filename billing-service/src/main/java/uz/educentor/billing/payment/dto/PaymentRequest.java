package uz.educentor.billing.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.billing.payment.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * @param paidAt when the money was received; now if empty
 */
public record PaymentRequest(
        @NotNull UUID studentId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod method,
        Instant paidAt,
        @Size(max = 500) String note
) {
}
