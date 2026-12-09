package uz.educentor.billing.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * @param zone   business time zone: periods, due dates and schedules are in this zone
 * @param dueDay day of the month the charge must be paid by (BR-03, default 10)
 */
@Validated
@ConfigurationProperties(prefix = "educentor.billing")
public record BillingProperties(
        @NotNull ZoneId zone,
        @Min(1) @Max(28) int dueDay
) {
}
