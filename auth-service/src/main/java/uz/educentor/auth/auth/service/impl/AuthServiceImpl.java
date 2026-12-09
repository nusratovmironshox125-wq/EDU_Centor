package uz.educentor.auth.auth.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.auth.auth.dto.LoginRequest;
import uz.educentor.auth.auth.dto.TokenResponse;
import uz.educentor.auth.auth.service.AuthService;
import uz.educentor.auth.parent.service.ParentLinkService;
import uz.educentor.auth.token.service.IssuedRefreshToken;
import uz.educentor.auth.token.service.RefreshTokenService;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.service.UserLookupService;
import uz.educentor.common.exception.UnauthorizedException;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtProperties;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    static final String INVALID_CREDENTIALS = "Invalid login or password";

    private final UserLookupService users;
    private final ParentLinkService parentLinks;
    private final RefreshTokenService refreshTokens;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = users.findByLogin(request.login())
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        return tokensFor(user, refreshTokens.issue(user.getId()));
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenResponse refresh(String refreshToken) {
        IssuedRefreshToken rotated = refreshTokens.rotate(refreshToken);
        User user = users.getRequired(rotated.userId());
        if (!user.isActive()) {
            refreshTokens.revokeAll(user.getId());
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        return tokensFor(user, rotated);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    private TokenResponse tokensFor(User user, IssuedRefreshToken refreshToken) {
        Set<UUID> children = user.getRole() == Role.PARENT ? parentLinks.childIds(user.getId()) : Set.of();
        String accessToken = jwtTokenService.issueAccessToken(
                new AuthenticatedUser(user.getId(), user.getRole(), children));
        return new TokenResponse(accessToken, refreshToken.value(), TokenResponse.BEARER,
                jwtProperties.accessTokenTtl().toSeconds());
    }
}
