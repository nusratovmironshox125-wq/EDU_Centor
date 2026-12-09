package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Liskov contract shared by every {@link GradingScheme}: any percent from 0 to 100 gives a result, with or
 * without config, and nothing throws {@link UnsupportedOperationException}.
 */
class GradingSchemeContractTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> PERCENTS = List.of("0", "0.01", "44.99", "45", "55.99", "56", "59.99", "60",
            "70.5", "71", "85.99", "86", "99.99", "100");

    static Stream<GradingScheme> schemes() {
        return new GradingSchemeRegistry(List.of(new Points100Scheme(), new FiveScaleScheme(), new CefrScheme(),
                new PassFailScheme())).all().stream();
    }

    static Stream<Arguments> schemesAndPercents() {
        return schemes().flatMap(scheme -> PERCENTS.stream().map(p -> Arguments.of(scheme, new BigDecimal(p))));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("schemesAndPercents")
    void convert_anyPercent_returnsResult(GradingScheme scheme, BigDecimal percent) {
        for (JsonNode config : new JsonNode[]{null, JSON.createObjectNode()}) {
            GradeResult result = scheme.convert(percent, config);

            assertThat(result.schemeCode()).isEqualTo(scheme.code());
            assertThat(result.percent()).isEqualByComparingTo(percent);
            assertThat(result.percent().scale()).isEqualTo(2);
            assertThat(result.display()).isNotBlank();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("schemes")
    void convert_outOfRange_rejectedWithIllegalArgument(GradingScheme scheme) {
        assertThatThrownBy(() -> scheme.convert(new BigDecimal("-0.01"), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheme.convert(new BigDecimal("100.01"), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheme.convert(null, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("schemes")
    void convert_nullAndEmptyConfig_useSameDefaults(GradingScheme scheme) {
        for (String percent : PERCENTS) {
            BigDecimal value = new BigDecimal(percent);
            assertThat(scheme.convert(value, null).display())
                    .isEqualTo(scheme.convert(value, JSON.createObjectNode()).display());
        }
    }
}
