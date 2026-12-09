package uz.educentor.auth.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * First admin account for local development. The password comes from {@code SEED_ADMIN_PASSWORD} in .env.
 */
@ConfigurationProperties(prefix = "educentor.seed.admin")
public record SeedAdminProperties(String fullName, String phone, String email, String password) {
}
