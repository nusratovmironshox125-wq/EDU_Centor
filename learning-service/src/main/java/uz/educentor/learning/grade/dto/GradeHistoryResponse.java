package uz.educentor.learning.grade.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GradeHistoryResponse(BigDecimal oldValue, BigDecimal newValue, UUID changedBy, Instant changedAt) {
}
