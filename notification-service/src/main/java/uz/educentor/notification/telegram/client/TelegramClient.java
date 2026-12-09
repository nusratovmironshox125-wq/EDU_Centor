package uz.educentor.notification.telegram.client;

/**
 * Telegram Bot API, only what the service needs.
 */
public interface TelegramClient {

    /**
     * @return true if Telegram accepted the message, false if it was only logged (no bot token)
     */
    boolean sendMessage(long chatId, String text);
}
