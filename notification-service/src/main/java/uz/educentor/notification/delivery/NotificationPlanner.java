package uz.educentor.notification.delivery;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.service.NotificationService;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Keeps only the channels each user can be reached on, then stores the notifications.
 */
@Component
@RequiredArgsConstructor
public class NotificationPlanner {

    private final SenderRegistry senders;
    private final NotificationService notifications;

    public List<UUID> plan(List<NotificationRequest> requests) {
        List<NotificationRequest> reachable = requests.stream()
                .map(request -> new NotificationRequest(request.userId(), request.type(), request.title(),
                        request.body(), reachableChannels(request)))
                .filter(request -> !request.channels().isEmpty())
                .toList();
        return notifications.create(reachable);
    }

    private Set<NotificationChannel> reachableChannels(NotificationRequest request) {
        return request.channels().stream()
                .filter(channel -> senders.forChannel(channel).map(s -> s.canReach(request.userId())).orElse(false))
                .collect(Collectors.toSet());
    }
}
