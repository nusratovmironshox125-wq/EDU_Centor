package uz.educentor.notification.telegram.client;

import java.util.function.Predicate;

/**
 * Retry only what can pass on the next try: network errors and 5xx/429, not 4xx such as a blocked bot.
 */
public class TelegramRetryPredicate implements Predicate<Throwable> {

    private static final String TOO_MANY_REQUESTS = "429";

    @Override
    public boolean test(Throwable error) {
        if (error instanceof TelegramApiException api) {
            return !api.isClientError() || api.getMessage().endsWith(TOO_MANY_REQUESTS);
        }
        return false;
    }
}
