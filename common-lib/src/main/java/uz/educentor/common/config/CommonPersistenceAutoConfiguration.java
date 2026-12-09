package uz.educentor.common.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import uz.educentor.common.persistence.SecurityAuditorAware;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * JPA auditing driven by the shared {@link Clock}, and registration of the common-lib entities and repositories
 * ({@code outbox_events}, {@code processed_events}) next to each service's own package.
 */
@AutoConfiguration(
        after = {CommonCoreAutoConfiguration.class, DataSourceAutoConfiguration.class},
        before = {HibernateJpaAutoConfiguration.class, JpaRepositoriesAutoConfiguration.class})
@ConditionalOnClass(name = "jakarta.persistence.EntityManager")
@ConditionalOnBean(DataSource.class)
@AutoConfigurationPackage(basePackages = {"uz.educentor.common.messaging", "uz.educentor.common.persistence"})
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider", auditorAwareRef = "securityAuditorAware")
public class CommonPersistenceAutoConfiguration {

    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(Instant.now(clock));
    }

    @Bean
    public SecurityAuditorAware securityAuditorAware() {
        return new SecurityAuditorAware();
    }
}
