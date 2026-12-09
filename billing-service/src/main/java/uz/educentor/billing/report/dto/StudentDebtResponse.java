package uz.educentor.billing.report.dto;

import uz.educentor.billing.charge.dto.ChargeResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * @param totalDebt   sum of the debts of all charges
 * @param credit      money paid in advance and not yet spent
 * @param openCharges charges with debt, oldest first
 */
public record StudentDebtResponse(UUID studentId, BigDecimal totalDebt, BigDecimal credit, long maxOverdueDays,
                                  List<ChargeResponse> openCharges) {
}
