package uz.educentor.auth.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.auth.user.entity.User;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;

import java.util.UUID;

/**
 * Translates auth changes into {@code edu.user} events (see docs/events.md).
 */
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    public static final String USER_CREATED = "user.created";
    public static final String USER_UPDATED = "user.updated";
    public static final String PARENT_LINKED = "parent.linked";
    public static final String PARENT_UNLINKED = "parent.unlinked";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void userCreated(User user) {
        publishUser(USER_CREATED, user);
    }

    public void userUpdated(User user) {
        publishUser(USER_UPDATED, user);
    }

    public void parentLinked(UUID parentId, UUID studentId) {
        publishLink(PARENT_LINKED, parentId, studentId);
    }

    public void parentUnlinked(UUID parentId, UUID studentId) {
        publishLink(PARENT_UNLINKED, parentId, studentId);
    }

    private void publishUser(String type, User user) {
        var payload = new UserPayload(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name(),
                user.isActive());
        publisher.publish(new OutboundEvent(Topics.USER, user.getId().toString(), type, VERSION, user.getId(),
                payload));
    }

    private void publishLink(String type, UUID parentId, UUID studentId) {
        publisher.publish(new OutboundEvent(Topics.USER, studentId.toString(), type, VERSION, parentId,
                new ParentLinkPayload(parentId, studentId)));
    }

    public record UserPayload(UUID userId, String fullName, String email, String role, boolean active) {
    }

    public record ParentLinkPayload(UUID parentId, UUID studentId) {
    }
}
