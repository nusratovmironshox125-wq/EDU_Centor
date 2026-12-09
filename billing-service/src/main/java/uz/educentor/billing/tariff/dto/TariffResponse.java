package uz.educentor.billing.tariff.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * @param coursePrice   price that comes from the academic course
 * @param currentPrice  price used for the current period (tariff or course price)
 * @param overrides     tariffs of the group, newest first
 */
public record TariffResponse(UUID groupId, String groupName, String courseName, BigDecimal coursePrice,
                             BigDecimal currentPrice, java.util.List<Override> overrides) {

    public record Override(UUID id, BigDecimal monthlyPrice, String validFrom, String note) {
    }
}
