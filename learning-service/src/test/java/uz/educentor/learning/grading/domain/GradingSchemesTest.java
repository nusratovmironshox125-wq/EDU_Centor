package uz.educentor.learning.grading.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * BR-09 conversions with default thresholds and with thresholds from config.
 */
class GradingSchemesTest {

    private final ObjectMapper json = new ObjectMapper();

    @ParameterizedTest
    @CsvSource({"100,5", "86,5", "85.99,4", "71,4", "70.99,3", "56,3", "55.99,2", "0,2"})
    void fiveScale_defaults(String percent, String expected) {
        assertThat(new FiveScaleScheme().convert(new BigDecimal(percent), null).display()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"95,C2", "80,C1", "79.99,B2", "60,B1", "45,A2", "44.99,A1"})
    void cefr_defaults(String percent, String expected) {
        assertThat(new CefrScheme().convert(new BigDecimal(percent), null).display()).isEqualTo(expected);
    }

    @Test
    void cefr_thresholdsFromConfig() throws Exception {
        var config = json.readTree("{\"thresholds\":[{\"min\":0,\"grade\":\"A1\"},{\"min\":50,\"grade\":\"B1\"}]}");

        assertThat(new CefrScheme().convert(new BigDecimal("50"), config).display()).isEqualTo("B1");
        assertThat(new CefrScheme().convert(new BigDecimal("49.99"), config).display()).isEqualTo("A1");
    }

    @Test
    void passFail_defaultAndConfiguredMinimum() throws Exception {
        assertThat(new PassFailScheme().convert(new BigDecimal("60"), null).display()).isEqualTo("PASS");
        assertThat(new PassFailScheme().convert(new BigDecimal("59.99"), null).display()).isEqualTo("FAIL");
        assertThat(new PassFailScheme().convert(new BigDecimal("70"), json.readTree("{\"passMin\":75}")).display())
                .isEqualTo("FAIL");
    }

    @Test
    void points100_showsPercent() {
        assertThat(new Points100Scheme().convert(new BigDecimal("87.5"), null).display()).isEqualTo("87.5");
        assertThat(new Points100Scheme().convert(new BigDecimal("87.555"), null).percent())
                .isEqualByComparingTo("87.56");
    }

    @Test
    void registry_unknownCode_rejected() {
        var registry = new GradingSchemeRegistry(java.util.List.of(new Points100Scheme()));

        assertThat(registry.get("POINTS_100")).isInstanceOf(Points100Scheme.class);
        assertThatThrownBy(() -> registry.get("NOPE")).isInstanceOf(IllegalArgumentException.class);
    }
}
