package uz.educentor.notification.telegram.client;

/**
 * A Bot API call failed. The message never contains the request URL (it holds the bot token).
 */
public class TelegramApiException extends RuntimeException {

    private final boolean clientError;

    public TelegramApiException(String message, boolean clientError) {
        super(message);
        this.clientError = clientError;
    }

    /** 4xx: a bad chat id or a blocked bot; retrying will not help. */
    public boolean isClientError() {
        return clientError;
    }
}
