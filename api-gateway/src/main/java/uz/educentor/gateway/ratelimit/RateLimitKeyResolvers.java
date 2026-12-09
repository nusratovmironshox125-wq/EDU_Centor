package uz.educentor.gateway.ratelimit;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import uz.educentor.gateway.security.JwtAuthenticationGlobalFilter;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.Optional;

/**
 * Rate limit keys: login is limited per client IP, everything else per user.
 */
@Configuration
public class RateLimitKeyResolvers {

    private static final String UNKNOWN = "unknown";

    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(InetSocketAddress::getAddress)
                .map(address -> "ip:" + address.getHostAddress())
                .orElse("ip:" + UNKNOWN));
    }

    @Bean
    @Primary
    public KeyResolver userKeyResolver() {
        KeyResolver byIp = ipKeyResolver();
        return exchange -> {
            String userId = exchange.getAttribute(JwtAuthenticationGlobalFilter.USER_ID_ATTRIBUTE);
            return userId != null ? Mono.just("user:" + userId) : byIp.resolve(exchange);
        };
    }
}
