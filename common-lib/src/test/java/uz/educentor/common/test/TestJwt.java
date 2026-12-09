package uz.educentor.common.test;

import uz.educentor.common.security.JwtProperties;

import java.time.Duration;

/**
 * Test-only JWT settings. The secret is not used anywhere outside tests.
 */
public final class TestJwt {

    public static final String SECRET = "test-only-secret-0123456789abcdef0123456789abcdef";
    public static final String ISSUER = "edu-centor";

    private TestJwt() {
    }

    public static JwtProperties properties() {
        return new JwtProperties(SECRET, ISSUER, Duration.ofMinutes(15), Duration.ofDays(7));
    }
}
