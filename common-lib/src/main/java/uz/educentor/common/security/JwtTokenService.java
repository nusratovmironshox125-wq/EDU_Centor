package uz.educentor.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Issues and validates HS256 access tokens. Claim names live here so every service reads them the same way.
 */
public class JwtTokenService {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_CHILDREN = "children";

    private final JwtProperties properties;
    private final Clock clock;
    private final SecretKey key;

    public JwtTokenService(JwtProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String issueAccessToken(AuthenticatedUser user) {
        Instant issuedAt = Instant.now(clock);
        var builder = Jwts.builder()
                .subject(user.id().toString())
                .issuer(properties.issuer())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plus(properties.accessTokenTtl())))
                .claim(CLAIM_ROLE, user.role().name());
        if (user.hasRole(Role.PARENT)) {
            builder.claim(CLAIM_CHILDREN, user.children().stream().map(UUID::toString).toList());
        }
        return builder.signWith(key).compact();
    }

    public AuthenticatedUser parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(properties.issuer())
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return toUser(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new InvalidTokenException("Invalid access token", ex);
        }
    }

    private static AuthenticatedUser toUser(Claims claims) {
        UUID id = UUID.fromString(claims.getSubject());
        Role role = Role.valueOf(claims.get(CLAIM_ROLE, String.class));
        Collection<?> rawChildren = claims.get(CLAIM_CHILDREN, Collection.class);
        Set<UUID> children = rawChildren == null ? Set.of() : rawChildren.stream()
                .map(Object::toString)
                .map(UUID::fromString)
                .collect(Collectors.toUnmodifiableSet());
        return new AuthenticatedUser(id, role, children);
    }
}
