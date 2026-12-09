package uz.educentor.notification.delivery;

import org.springframework.stereotype.Component;
import uz.educentor.notification.notification.entity.NotificationChannel;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the sender of a channel from every {@link NotificationSender} bean.
 */
@Component
public class SenderRegistry {

    private final Map<NotificationChannel, NotificationSender> senders = new EnumMap<>(NotificationChannel.class);

    public SenderRegistry(List<NotificationSender> all) {
        all.forEach(sender -> {
            if (senders.put(sender.channel(), sender) != null) {
                throw new IllegalStateException("Two senders for " + sender.channel());
            }
        });
    }

    public Optional<NotificationSender> forChannel(NotificationChannel channel) {
        return Optional.ofNullable(senders.get(channel));
    }
}
