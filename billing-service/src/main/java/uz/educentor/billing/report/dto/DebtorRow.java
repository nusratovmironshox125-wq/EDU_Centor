package uz.educentor.billing.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DebtorRow(UUID studentId, String fullName, UUID groupId, String groupName, String period,
                        BigDecimal amount, BigDecimal paid, BigDecimal debt, LocalDate dueDate, long overdueDays) {
}
