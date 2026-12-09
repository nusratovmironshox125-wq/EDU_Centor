package uz.educentor.notification.telegram.service;

import uz.educentor.notification.telegram.dto.LinkCodeResponse;
import uz.educentor.notification.telegram.dto.TelegramUpdate;

import java.util.Optional;
import java.util.UUID;

public interface TelegramLinkService {

    /** New one-time code for the current user (replaces an older code). */
    LinkCodeResponse newCode();

    /** Handles {@code /start <code>} from the bot. Unknown or expired codes get a short answer. */
    void handleUpdate(TelegramUpdate update);

    Optional<Long> chatIdOf(UUID userId);
}
