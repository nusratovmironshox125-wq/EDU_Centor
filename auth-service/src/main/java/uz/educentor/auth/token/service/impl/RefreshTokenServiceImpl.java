package uz.educentor.auth.token.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.auth.token.entity.RefreshToken;
import uz.educentor.auth.token.repository.RefreshTokenRepository;
import uz.educentor.auth.token.service.IssuedRefreshToken;
import uz.educentor.auth.token.service.RefreshTokenService;
import uz.educentor.auth.token.service.TokenHasher;
import uz.educentor.common.exception.UnauthorizedException;
import uz.educentor.common.security.JwtProperties;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    static final String INVALID_REFRESH_TOKEN = "Invalid refresh token";

    private final RefreshTokenRepository repository;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    @Override
    @Transactional
    public IssuedRefreshToken issue(UUID userId) {
        String raw = TokenHasher.newToken();
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setTokenHash(TokenHasher.hash(raw));
        token.setExpiresAt(Instant.now(clock).plus(jwtProperties.refreshTokenTtl()));
        repository.save(token);
        return new IssuedRefreshToken(userId, raw);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public IssuedRefreshToken rotate(String rawToken) {
        RefreshToken token = find(rawToken);
        if (token.isRevoked()) {
            log.warn("Revoked refresh token reused, revoking all tokens of user {}", token.getUserId());
            repository.revokeAllByUserId(token.getUserId());
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN);
        }
        if (!token.isUsable(Instant.now(clock))) {
            throw new UnauthorizedException(INVALID_REFRESH_TOKEN);
        }
        token.setRevoked(true);
        return issue(token.getUserId());
    }

    @Override
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(TokenHasher.hash(rawToken)).ifPresent(token -> token.setRevoked(true));
    }

    @Override
    @Transactional
    public void revokeAll(UUID userId) {
        repository.revokeAllByUserId(userId);
    }

    private RefreshToken find(String rawToken) {
        return repository.findByTokenHash(TokenHasher.hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException(INVALID_REFRESH_TOKEN));
    }
}
