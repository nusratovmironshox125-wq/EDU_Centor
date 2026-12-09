package uz.educentor.common.test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Full Spring context with a real PostgreSQL (Testcontainers), in-memory file storage, a test-only JWT secret
 * and the outbox relay off.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@ActiveProfiles("test")
@Import({PostgresTestcontainersConfiguration.class, InMemoryStorageTestConfiguration.class})
@TestPropertySource(properties = {
        "educentor.jwt.secret=" + TestJwt.SECRET,
        "educentor.outbox.relay-enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
public @interface ServiceIntegrationTest {
}
