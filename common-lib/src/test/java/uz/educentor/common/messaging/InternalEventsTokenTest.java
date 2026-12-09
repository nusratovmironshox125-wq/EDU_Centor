package uz.educentor.common.messaging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InternalEventsTokenTest {

    private static final String JWT_SECRET = "a-very-long-jwt-secret-of-at-least-32-chars";

    @Test
    void of_jwtSecret_derivesStableTokenThatIsNotTheSecret() {
        InternalEventsToken first = InternalEventsToken.of(null, JWT_SECRET);
        InternalEventsToken second = InternalEventsToken.of("", JWT_SECRET);

        assertThat(first.value()).isEqualTo(second.value()).doesNotContain(JWT_SECRET);
        assertThat(first.matches(second.value())).isTrue();
        assertThat(first.matches(null)).isFalse();
        assertThat(InternalEventsToken.of(null, JWT_SECRET + "x").value()).isNotEqualTo(first.value());
        assertThat(first.toString()).doesNotContain(first.value());
    }

    @Test
    void of_explicitToken_winsOverJwtSecret() {
        assertThat(InternalEventsToken.of("shared", JWT_SECRET).value()).isEqualTo("shared");
    }

    @Test
    void of_noSecretAtAll_failsFast() {
        assertThatThrownBy(() -> InternalEventsToken.of(null, " ")).isInstanceOf(IllegalStateException.class);
    }
}
