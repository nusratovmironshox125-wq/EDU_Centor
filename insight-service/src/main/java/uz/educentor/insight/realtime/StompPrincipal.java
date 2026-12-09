package uz.educentor.insight.realtime;

import java.security.Principal;
import java.util.UUID;

/**
 * WebSocket user; the name is the user id, so {@code convertAndSendToUser(userId, ...)} reaches all their tabs.
 */
public record StompPrincipal(UUID userId) implements Principal {

    @Override
    public String getName() {
        return userId.toString();
    }
}
