package uz.educentor.academic.course.domain;

import uz.educentor.academic.course.entity.GradeComponent;
import uz.educentor.common.exception.BusinessException;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Component weights must be between 0 and 100 and add up to exactly 100.
 */
public final class CourseWeightsValidator {

    static final BigDecimal TOTAL = BigDecimal.valueOf(100);

    private CourseWeightsValidator() {
    }

    public static void validate(Map<GradeComponent, BigDecimal> weights) {
        if (weights == null || weights.isEmpty()) {
            throw new BusinessException("At least one grade component weight is required");
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal weight : weights.values()) {
            if (weight == null || weight.signum() <= 0 || weight.compareTo(TOTAL) > 0) {
                throw new BusinessException("Each weight must be greater than 0 and at most 100");
            }
            sum = sum.add(weight);
        }
        if (sum.compareTo(TOTAL) != 0) {
            throw new BusinessException("Weights must add up to 100, got " + sum.stripTrailingZeros().toPlainString());
        }
    }
}
