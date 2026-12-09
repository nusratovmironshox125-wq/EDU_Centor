package uz.educentor.insight.realtime;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;

/**
 * CONNECT must carry {@code Authorization: Bearer <access token>}. Clients may only subscribe to their own
 * queue and may not send messages.
 */
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    static final String USER_QUEUE_PREFIX = "/user/queue/";
    private static final String BEARER = "Bearer ";

    private final JwtTokenService tokens;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
            if (header == null || !header.startsWith(BEARER)) {
                throw new MessageDeliveryException("Authentication required");
            }
            AuthenticatedUser user;
            try {
                user = tokens.parse(header.substring(BEARER.length()));
            } catch (RuntimeException ex) {
                throw new MessageDeliveryException("Invalid access token");
            }
            accessor.setUser(new StompPrincipal(user.id()));
        } else if (command == StompCommand.SUBSCRIBE) {
            String destination = accessor.getDestination();
            if (accessor.getUser() == null || destination == null || !destination.startsWith(USER_QUEUE_PREFIX)) {
                throw new MessageDeliveryException("Only /user/queue/** can be subscribed");
            }
        } else if (command == StompCommand.SEND) {
            throw new MessageDeliveryException("Sending is not supported");
        }
        return message;
    }
}
