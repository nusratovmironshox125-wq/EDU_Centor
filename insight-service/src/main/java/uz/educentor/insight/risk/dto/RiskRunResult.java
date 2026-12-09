package uz.educentor.insight.risk.dto;

import java.time.LocalDate;

/**
 * @param calculated student/group pairs scored
 * @param changed    pairs whose level changed (a {@code risk.level-changed} event each)
 */
public record RiskRunResult(LocalDate week, int calculated, int changed) {
}
