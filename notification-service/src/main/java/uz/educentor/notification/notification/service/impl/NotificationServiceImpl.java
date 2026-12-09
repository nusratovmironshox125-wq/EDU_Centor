package uz.educentor.notification.notification.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.dto.NotificationResponse;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationStatus;
import uz.educentor.notification.notification.repository.NotificationRepository;
import uz.educentor.notification.notification.service.NotificationService;
import uz.educentor.notification.notification.service.NotificationsCreated;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int MAX_ERROR = 500;

    private final NotificationRepository repository;
    private final CurrentUserProvider currentUser;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public List<UUID> create(List<NotificationRequest> requests) {
        List<UUID> ids = new ArrayList<>();
        for (NotificationRequest request : requests) {
            for (NotificationChannel channel : request.channels()) {
                ids.add(store(request, channel).getId());
            }
        }
        if (!ids.isEmpty()) {
            events.publishEvent(new NotificationsCreated(List.copyOf(ids)));
        }
        return ids;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> mine(boolean unreadOnly, Pageable pageable) {
        UUID userId = currentUser.current().id();
        Page<Notification> page = unreadOnly
                ? repository.findByUserIdAndChannelAndReadAtIsNullOrderByCreatedAtDesc(userId,
                NotificationChannel.IN_APP, pageable)
                : repository.findByUserIdAndChannelOrderByCreatedAtDesc(userId, NotificationChannel.IN_APP,
                pageable);
        return page.map(NotificationServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByUserIdAndChannelAndReadAtIsNull(currentUser.current().id(),
                NotificationChannel.IN_APP);
    }

    @Override
    @Transactional
    public NotificationResponse markRead(UUID id) {
        UUID userId = currentUser.current().id();
        // Someone else's message looks the same as a missing one.
        Notification notification = repository.findById(id)
                .filter(n -> n.getUserId().equals(userId) && n.getChannel() == NotificationChannel.IN_APP)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now(clock));
        }
        return toResponse(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> find(UUID id) {
        return repository.findById(id);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(UUID id) {
        update(id, NotificationStatus.SENT, null);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSkipped(UUID id, String reason) {
        update(id, NotificationStatus.SKIPPED, reason);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID id, String error) {
        update(id, NotificationStatus.FAILED, error);
    }

    private void update(UUID id, NotificationStatus status, String note) {
        repository.findById(id).ifPresent(notification -> {
            notification.setStatus(status);
            notification.setError(note == null ? null : note.substring(0, Math.min(note.length(), MAX_ERROR)));
            if (status == NotificationStatus.SENT) {
                notification.setSentAt(Instant.now(clock));
            }
        });
    }

    private Notification store(NotificationRequest request, NotificationChannel channel) {
        Notification notification = new Notification();
        notification.setUserId(request.userId());
        notification.setChannel(channel);
        notification.setType(request.type());
        notification.setTitle(request.title());
        notification.setBody(request.body());
        notification.setStatus(NotificationStatus.PENDING);
        return repository.save(notification);
    }

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getCreatedAt(),
                n.getReadAt());
    }
}
