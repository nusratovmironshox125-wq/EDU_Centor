package uz.educentor.auth.token.service;

import java.util.UUID;

public interface RefreshTokenService {

    IssuedRefreshToken issue(UUID userId);

    /**
     * Revokes the presented token and issues a new one (rotation). Presenting an already revoked token revokes
     * every token of that user, because it means the token was stolen and reused.
     */
    IssuedRefreshToken rotate(String rawToken);

    void revoke(String rawToken);

    void revokeAll(UUID userId);
}
