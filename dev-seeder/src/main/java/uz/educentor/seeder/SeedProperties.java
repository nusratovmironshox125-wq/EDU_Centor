package uz.educentor.seeder;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;

/**
 * @param patience how long a call that depends on data from another service is retried
 */
@ConfigurationProperties(prefix = "educentor.seed")
public record SeedProperties(Services services, String adminLogin, String adminPassword, String demoPassword,
                             ZoneId zone, Duration patience) {

    public record Services(String auth, String academic, String learning, String media, String billing,
                           String insight) {
    }
}
