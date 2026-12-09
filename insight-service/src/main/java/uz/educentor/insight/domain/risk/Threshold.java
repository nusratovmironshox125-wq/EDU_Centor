package uz.educentor.insight.domain.risk;

/**
 * Two steps of a rule: a warning and a high value, each with its points.
 */
public record Threshold(int warnValue, int warnPoints, int highValue, int highPoints) {
}
