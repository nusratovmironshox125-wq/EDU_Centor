package uz.educentor.gateway.security;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import uz.educentor.gateway.web.JsonErrorWriter;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Rejects /api requests without a valid access token before they reach a service.
 * Services check the token again (zero trust).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_ATTRIBUTE = "educentor.userId";
    static final String API_PREFIX = "/api/";
    private static final String BEARER_PREFIX = "Bearer ";
    /** Run before routing and rate limiting. */
    private static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 10;

    private final JwtVerifier verifier;
    private final GatewayJwtProperties properties;
    private final JsonErrorWriter errorWriter;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var request = exchange.getRequest();
        String path = request.getPath().value();
        if (!path.startsWith(API_PREFIX) || request.getMethod() == HttpMethod.OPTIONS || isPublic(path)) {
            return chain.filter(exchange);
        }
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return errorWriter.write(exchange, HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return verifier.verify(header.substring(BEARER_PREFIX.length()))
                .map(user -> {
                    exchange.getAttributes().put(USER_ID_ATTRIBUTE, user.id());
                    return chain.filter(exchange);
                })
                .orElseGet(() -> errorWriter.write(exchange, HttpStatus.UNAUTHORIZED, "Invalid access token"));
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    private boolean isPublic(String path) {
        PathContainer container = PathContainer.parsePath(path);
        return publicPatterns().stream().anyMatch(pattern -> pattern.matches(container));
    }

    private List<PathPattern> publicPatterns() {
        return properties.publicPaths().stream().map(PathPatternParser.defaultInstance::parse).toList();
    }
}
