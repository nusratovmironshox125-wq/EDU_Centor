package uz.educentor.notification.delivery;

import org.junit.jupiter.api.Test;
import uz.educentor.notification.notification.entity.NotificationChannel;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SenderRegistryTest {

    @Test
    void findsSenderByChannel_andEmptyForUnknown() {
        SenderRegistry registry = new SenderRegistry(List.of(sender(NotificationChannel.IN_APP)));

        assertThat(registry.forChannel(NotificationChannel.IN_APP)).isPresent();
        assertThat(registry.forChannel(NotificationChannel.EMAIL)).isEmpty();
    }

    @Test
    void twoSendersForOneChannel_failFast() {
        assertThatThrownBy(() -> new SenderRegistry(List.of(sender(NotificationChannel.EMAIL),
                sender(NotificationChannel.EMAIL)))).isInstanceOf(IllegalStateException.class);
    }

    private static NotificationSender sender(NotificationChannel channel) {
        return new NotificationSender() {
            @Override
            public NotificationChannel channel() {
                return channel;
            }

            @Override
            public boolean canReach(UUID userId) {
                return true;
            }

            @Override
            public void deliver(UUID notificationId) {
            }
        };
    }
}
