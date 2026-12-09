package uz.educentor.notification.telegram.client;

import lombok.extern.slf4j.Slf4j;

/**
 * Used when {@code TELEGRAM_BOT_TOKEN} is empty: the service keeps working and messages go to the log.
 */
@Slf4j
public class LoggingTelegramClient implements TelegramClient {

    @Override
    public boolean sendMessage(long chatId, String text) {
        log.info("Telegram (no bot token) to chat {}: {}", chatId, text.replace('\n', ' '));
        return false;
    }
}
