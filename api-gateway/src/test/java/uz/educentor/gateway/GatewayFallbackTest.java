package uz.educentor.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Every service is unreachable: the circuit breaker answers 503 in the common JSON shape instead of a raw error.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayFallbackTest {

    static final String SECRET = "test-only-secret-0123456789abcdef0123456789abcdef";
    /** Nothing listens on port 9 (discard) on the test machine. */
    static final String DOWN = "http://127.0.0.1:9";

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("educentor.jwt.secret", () -> SECRET);
        for (String service : new String[]{"auth", "academic", "learning", "billing", "media", "insight",
                "notification"}) {
            registry.add("educentor.services." + service, () -> DOWN);
        }
    }

    @Autowired
    private WebTestClient webClient;

    @Test
    void serviceDown_returns503Json() {
        webClient.get().uri("/api/v1/groups").header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.message").value(message -> org.assertj.core.api.Assertions.assertThat((String) message)
                        .contains("academic"));
    }

    @Test
    void publicRouteDown_returns503TooButNot401() {
        webClient.post().uri("/api/v1/auth/refresh").exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static String token() {
        Instant expiresAt = Instant.now().plusSeconds(60);
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .issuer("edu-centor")
                .claim("role", "ADMIN")
                .issuedAt(Date.from(expiresAt.minusSeconds(900)))
                .expiration(Date.from(expiresAt))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
