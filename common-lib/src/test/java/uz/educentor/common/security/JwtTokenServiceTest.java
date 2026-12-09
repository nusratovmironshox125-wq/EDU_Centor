package uz.educentor.common.security;

import org.junit.jupiter.api.Test;
import uz.educentor.common.test.TestJwt;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private final JwtTokenService service = serviceAt(NOW);

    @Test
    void parse_tokenIssuedForParent_returnsRoleAndChildren() {
        UUID child = UUID.randomUUID();
        var parent = new AuthenticatedUser(UUID.randomUUID(), Role.PARENT, Set.of(child));

        AuthenticatedUser parsed = service.parse(service.issueAccessToken(parent));

        assertThat(parsed).isEqualTo(parent);
    }

    @Test
    void parse_tokenIssuedForTeacher_hasNoChildren() {
        var teacher = new AuthenticatedUser(UUID.randomUUID(), Role.TEACHER, Set.of(UUID.randomUUID()));

        AuthenticatedUser parsed = service.parse(service.issueAccessToken(teacher));

        assertThat(parsed.role()).isEqualTo(Role.TEACHER);
        assertThat(parsed.children()).isEmpty();
    }

    @Test
    void parse_expiredToken_throwsInvalidToken() {
        String token = service.issueAccessToken(new AuthenticatedUser(UUID.randomUUID(), Role.ADMIN, null));
        JwtTokenService later = serviceAt(NOW.plus(Duration.ofMinutes(16)));

        assertThatThrownBy(() -> later.parse(token)).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void parse_tokenSignedWithOtherKey_throwsInvalidToken() {
        var otherProperties = new JwtProperties("another-secret-0123456789abcdef0123456789abcdef",
                TestJwt.ISSUER, Duration.ofMinutes(15), Duration.ofDays(7));
        var other = new JwtTokenService(otherProperties, Clock.fixed(NOW, ZoneOffset.UTC));
        String foreign = other.issueAccessToken(new AuthenticatedUser(UUID.randomUUID(), Role.ADMIN, null));

        assertThatThrownBy(() -> service.parse(foreign)).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void parse_garbage_throwsInvalidToken() {
        assertThatThrownBy(() -> service.parse("not-a-jwt")).isInstanceOf(InvalidTokenException.class);
    }

    private static JwtTokenService serviceAt(Instant instant) {
        return new JwtTokenService(TestJwt.properties(), Clock.fixed(instant, ZoneOffset.UTC));
    }
}
