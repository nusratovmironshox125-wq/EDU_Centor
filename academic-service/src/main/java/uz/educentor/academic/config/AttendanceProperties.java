package uz.educentor.academic.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/**
 * @param lateWeight weight of a LATE mark in the attendance rate (BR-07)
 */
@Validated
@ConfigurationProperties(prefix = "educentor.attendance")
public record AttendanceProperties(@NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal lateWeight) {
}
