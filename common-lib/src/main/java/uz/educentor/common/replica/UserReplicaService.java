package uz.educentor.common.replica;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.security.Role;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Applies {@code edu.user} events to {@code user_profiles} / {@code parent_children} and answers lookups.
 */
@RequiredArgsConstructor
public class UserReplicaService implements UserDirectory {

    public static final String USER_CREATED = "user.created";
    public static final String USER_UPDATED = "user.updated";
    public static final String PARENT_LINKED = "parent.linked";
    public static final String PARENT_UNLINKED = "parent.unlinked";

    private final UserProfileRepository profiles;
    private final ParentChildRepository parentChildren;
    private final EventEnvelopeReader reader;
    private final Clock clock;

    @Transactional
    public void apply(EventEnvelope envelope) {
        switch (envelope.eventType()) {
            case USER_CREATED, USER_UPDATED -> upsert(reader.payload(envelope, UserPayload.class));
            case PARENT_LINKED -> link(reader.payload(envelope, ParentLinkPayload.class));
            case PARENT_UNLINKED -> unlink(reader.payload(envelope, ParentLinkPayload.class));
            default -> {
                // other event types on the topic are not part of the replica
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfile requireActive(UUID userId, Role role) {
        UserProfile profile = profiles.findById(userId)
                .orElseThrow(() -> new BusinessException("Unknown user " + userId));
        if (!profile.isActive() || profile.getRole() != role) {
            throw new BusinessException("User " + userId + " is not an active " + role);
        }
        return profile;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, UserProfile> findAll(Collection<UUID> userIds) {
        return profiles.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(UserProfile::getId, Function.identity()));
    }

    @Override
    @Transactional(readOnly = true)
    public Collection<UUID> parentsOf(UUID studentId) {
        return parentChildren.findParentIds(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public Collection<UUID> activeIdsWithRole(Role role) {
        return profiles.findActiveIdsByRole(role);
    }

    private void upsert(UserPayload payload) {
        UserProfile profile = profiles.findById(payload.userId()).orElseGet(() -> new UserProfile(payload.userId()));
        profile.setFullName(payload.fullName());
        profile.setEmail(payload.email());
        profile.setRole(Role.valueOf(payload.role()));
        profile.setActive(payload.active());
        profile.setUpdatedAt(Instant.now(clock));
        profiles.save(profile);
    }

    private void link(ParentLinkPayload payload) {
        ParentChildId id = new ParentChildId(payload.parentId(), payload.studentId());
        if (!parentChildren.existsById(id)) {
            parentChildren.save(new ParentChild(id));
        }
    }

    private void unlink(ParentLinkPayload payload) {
        parentChildren.deleteById(new ParentChildId(payload.parentId(), payload.studentId()));
    }

    public record UserPayload(UUID userId, String fullName, String email, String role, boolean active) {
    }

    public record ParentLinkPayload(UUID parentId, UUID studentId) {
    }
}
