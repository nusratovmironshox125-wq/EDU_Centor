package uz.educentor.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ApiGatewayApplicationTests {

    static final String SECRET = "test-only-secret-0123456789abcdef0123456789abcdef";
    static final String ISSUER = "edu-centor";
    static final StubBackend BACKEND = new StubBackend();
    static final StubBackend LEARNING = new StubBackend("learning");
    static final StubBackend BILLING = new StubBackend("billing");
    static final StubBackend MEDIA = new StubBackend("media");
    static final StubBackend INSIGHT = new StubBackend("insight");
    static final StubBackend NOTIFICATION = new StubBackend("notification");

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("educentor.jwt.secret", () -> SECRET);
        registry.add("educentor.services.auth", BACKEND::url);
        registry.add("educentor.services.academic", BACKEND::url);
        registry.add("educentor.services.learning", LEARNING::url);
        registry.add("educentor.services.billing", BILLING::url);
        registry.add("educentor.services.media", MEDIA::url);
        registry.add("educentor.services.insight", INSIGHT::url);
        registry.add("educentor.services.notification", NOTIFICATION::url);
    }

    @Autowired
    private WebTestClient webClient;

    @LocalServerPort
    private int port;

    @Test
    void health_withoutToken_isUp() {
        webClient.get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void protectedRoute_withoutToken_returns401Json() {
        webClient.get().uri("/api/v1/users/me").exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.message").isEqualTo("Authentication required");
    }

    @Test
    void protectedRoute_withForgedToken_returns401() {
        String forged = token("another-secret-0123456789abcdef0123456789abcdef", Instant.now().plusSeconds(60));

        webClient.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + forged).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedRoute_withExpiredToken_returns401() {
        String expired = token(SECRET, Instant.now().minusSeconds(60));

        webClient.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedRoute_withValidToken_isForwardedWithHeaders() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        webClient.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.path").isEqualTo("/api/v1/users/me")
                .jsonPath("$.auth").isEqualTo("present")
                .jsonPath("$.correlation").isEqualTo("present");
    }

    @Test
    void academicRoutes_withValidToken_areForwarded() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/groups/1/lessons", "/api/v1/courses",
                "/api/v1/students/42/attendance", "/api/v1/lessons/7/attendance"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.path").isEqualTo(path);
        }
    }

    @Test
    void learningRoutes_winOverAcademicGroupRoute() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/groups/1/assignments", "/api/v1/groups/1/gradebook",
                "/api/v1/students/42/grades", "/api/v1/quizzes/5", "/api/v1/attempts/6/submit"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.path").isEqualTo(path).jsonPath("$.backend").isEqualTo("learning");
        }
        webClient.get().uri("/api/v1/groups/1/lessons").header(HttpHeaders.AUTHORIZATION, "Bearer " + valid)
                .exchange().expectBody().jsonPath("$.backend").isEqualTo("default");
    }

    @Test
    void billingRoutes_areForwarded() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/payments/debtors/export", "/api/v1/tariffs",
                "/api/v1/students/42/debt", "/api/v1/students/42/payment-calendar"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.backend").isEqualTo("billing");
        }
    }

    @Test
    void mediaRoutes_winOverAcademicGroupRoute() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/groups/1/materials", "/api/v1/groups/1/videos",
                "/api/v1/materials/7/download", "/api/v1/videos/8/stream-url", "/api/v1/videos/8/analytics"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.path").isEqualTo(path).jsonPath("$.backend").isEqualTo("media");
        }
    }

    @Test
    void insightRoutes_winOverAcademicRoutes() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/dashboard/teacher", "/api/v1/groups/1/stats",
                "/api/v1/students/2/stats", "/api/v1/students/2/risk", "/api/v1/reports/attendance",
                "/api/v1/risk/students"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.path").isEqualTo(path).jsonPath("$.backend").isEqualTo("insight");
        }
        webClient.get().uri("/api/v1/students/2/attendance").header(HttpHeaders.AUTHORIZATION, "Bearer " + valid)
                .exchange().expectBody().jsonPath("$.backend").isEqualTo("default");
    }

    @Test
    void notificationRoutes_areForwarded_andTelegramWebhookNeedsNoToken() {
        String valid = token(SECRET, Instant.now().plusSeconds(60));

        for (String path : new String[]{"/api/v1/notifications", "/api/v1/notifications/unread-count"}) {
            webClient.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + valid).exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.backend").isEqualTo("notification");
        }
        webClient.post().uri("/api/v1/telegram/webhook").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.backend").isEqualTo("notification");
        webClient.post().uri("/api/v1/telegram/link-code").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void login_isPublicAndLimitedToFivePerMinute() {
        for (int i = 0; i < 5; i++) {
            login("10.0.0.1").expectStatus().isOk();
        }
        login("10.0.0.1").expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void cors_preflightFromFrontend_isAllowed() {
        realHttpClient().options().uri("/api/v1/users/me")
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");
    }

    @Test
    void cors_preflightFromUnknownOrigin_isRejected() {
        realHttpClient().options().uri("/api/v1/users/me")
                .header(HttpHeaders.ORIGIN, "http://evil.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void swaggerUi_isServed() {
        webClient.get().uri("/swagger-ui.html").exchange()
                .expectStatus().is3xxRedirection();
    }

    /** CORS checks compare the Origin with the real request host, so use a real HTTP connection. */
    private WebTestClient realHttpClient() {
        return WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    private WebTestClient.ResponseSpec login(String forwardedFor) {
        return webClient.mutate().responseTimeout(Duration.ofSeconds(10)).build()
                .post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"login\":\"x\",\"password\":\"y\"}")
                .exchange();
    }

    private static String token(String secret, Instant expiresAt) {
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .claim("role", "ADMIN")
                .issuedAt(Date.from(expiresAt.minusSeconds(900)))
                .expiration(Date.from(expiresAt))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
