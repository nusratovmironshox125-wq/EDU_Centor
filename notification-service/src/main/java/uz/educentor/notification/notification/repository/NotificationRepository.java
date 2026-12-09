package uz.educentor.notification.notification.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationChannel;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserIdAndChannelOrderByCreatedAtDesc(UUID userId, NotificationChannel channel,
                                                                  Pageable pageable);

    Page<Notification> findByUserIdAndChannelAndReadAtIsNullOrderByCreatedAtDesc(UUID userId,
                                                                                NotificationChannel channel,
                                                                                Pageable pageable);

    long countByUserIdAndChannelAndReadAtIsNull(UUID userId, NotificationChannel channel);

    List<Notification> findByUserId(UUID userId);
}
