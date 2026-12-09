package uz.educentor.gateway.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Same secret and issuer as the services ({@code JWT_SECRET} in .env).
 *
 * @param publicPaths paths under /api that need no token (login, refresh, Telegram webhook)
 */
@Validated
@ConfigurationProperties(prefix = "educentor.jwt")
public record GatewayJwtProperties(
        @NotBlank @Size(min = MIN_SECRET_LENGTH) String secret,
        @NotBlank String issuer,
        List<String> publicPaths
) {
    public static final int MIN_SECRET_LENGTH = 32;

    public GatewayJwtProperties {
        publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }
}
