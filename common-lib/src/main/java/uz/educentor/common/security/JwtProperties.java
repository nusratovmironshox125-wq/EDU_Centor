package uz.educentor.common.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * JWT settings. The secret comes from the {@code JWT_SECRET} environment variable.
 */
@Validated
@ConfigurationProperties(prefix = "educentor.jwt")
public record JwtProperties(
        @NotBlank @Size(min = MIN_SECRET_LENGTH) String secret,
        @NotBlank String issuer,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl
) {
    /** HS256 needs at least 256 bits of key material. */
    public static final int MIN_SECRET_LENGTH = 32;
}
