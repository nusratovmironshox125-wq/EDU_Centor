package uz.educentor.insight.domain.risk;

/**
 * One signal that raised the score.
 *
 * @param code   stable rule code, for example {@code CONSECUTIVE_ABSENCES}
 * @param points points added
 * @param detail short English explanation with the measured value
 */
public record RiskReason(String code, int points, String detail) {
}
