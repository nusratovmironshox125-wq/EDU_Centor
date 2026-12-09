package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * {@code PASS_FAIL}: ≥ {@code config.passMin} (default 60) → PASS.
 */
public class PassFailScheme implements GradingScheme {

    public static final String CODE = "PASS_FAIL";
    public static final String PASS = "PASS";
    public static final String FAIL = "FAIL";

    private static final String PASS_MIN = "passMin";
    private static final BigDecimal DEFAULT_PASS_MIN = BigDecimal.valueOf(60);

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public GradeResult convert(BigDecimal percent, JsonNode config) {
        BigDecimal value = Percent.normalize(percent);
        BigDecimal passMin = config != null && config.hasNonNull(PASS_MIN)
                ? config.get(PASS_MIN).decimalValue()
                : DEFAULT_PASS_MIN;
        return new GradeResult(CODE, value, value.compareTo(passMin) >= 0 ? PASS : FAIL);
    }
}
