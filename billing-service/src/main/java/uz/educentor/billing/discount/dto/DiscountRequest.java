package uz.educentor.billing.discount.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.educentor.billing.discount.entity.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DiscountRequest(
        @NotNull UUID studentId,
        @NotNull DiscountType type,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percent,
        @NotNull LocalDate validFrom,
        LocalDate validUntil,
        @Size(max = 500) String note
) {
}
