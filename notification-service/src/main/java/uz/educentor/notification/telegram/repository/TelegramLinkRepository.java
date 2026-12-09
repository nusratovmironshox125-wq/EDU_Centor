package uz.educentor.notification.telegram.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.notification.telegram.entity.TelegramLink;

import java.util.Optional;
import java.util.UUID;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, UUID> {

    Optional<TelegramLink> findByLinkCode(String linkCode);

    Optional<TelegramLink> findByChatId(Long chatId);
}
