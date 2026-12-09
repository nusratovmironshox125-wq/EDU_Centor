package uz.educentor.auth.token.service;

import java.util.UUID;

/**
 * A freshly issued refresh token: the raw value goes to the client, only its hash is stored.
 */
public record IssuedRefreshToken(UUID userId, String value) {
}
