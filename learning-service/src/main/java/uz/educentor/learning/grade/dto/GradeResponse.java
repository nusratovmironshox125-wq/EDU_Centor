package uz.educentor.learning.grade.dto;

import uz.educentor.learning.grade.entity.GradeSourceType;
import uz.educentor.learning.grading.domain.GradeComponent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record GradeResponse(UUID id, UUID studentId, UUID groupId, GradeComponent component,
                            GradeSourceType sourceType, UUID sourceId, String title, BigDecimal valuePercent,
                            UUID gradedBy, Instant updatedAt) {
}
