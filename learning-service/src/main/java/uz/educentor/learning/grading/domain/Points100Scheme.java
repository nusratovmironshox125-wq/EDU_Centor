package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * {@code POINTS_100}: the percent itself.
 */
public class Points100Scheme implements GradingScheme {

    public static final String CODE = "POINTS_100";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public GradeResult convert(BigDecimal percent, JsonNode config) {
        BigDecimal value = Percent.normalize(percent);
        return new GradeResult(CODE, value, value.stripTrailingZeros().toPlainString());
    }
}
