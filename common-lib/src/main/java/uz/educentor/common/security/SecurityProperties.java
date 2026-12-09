package uz.educentor.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Service specific security settings.
 *
 * @param publicPaths extra Ant-style paths that need no token (for example {@code /api/v1/auth/login})
 */
@ConfigurationProperties(prefix = "educentor.security")
public record SecurityProperties(List<String> publicPaths) {

    public SecurityProperties {
        publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }
}
