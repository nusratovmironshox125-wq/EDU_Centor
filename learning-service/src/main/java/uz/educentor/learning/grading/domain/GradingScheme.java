package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * BR-09 strategy. Contract (checked by {@code GradingSchemeContractTest}): accepts any percent from 0 to 100,
 * always returns a {@link GradeResult}, never throws {@link UnsupportedOperationException}.
 * Thresholds come from the scheme {@code config}; an empty config falls back to the BR-09 defaults.
 */
public interface GradingScheme {

    String code();

    GradeResult convert(BigDecimal percent, JsonNode config);
}
