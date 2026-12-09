package uz.educentor.notification.telegram.client;

import java.util.function.Predicate;

/**
 * A 4xx for one chat (the user blocked the bot) says nothing about the Bot API's health, so the circuit breaker
 * does not count it.
 */
public class TelegramClientErrorPredicate implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable error) {
        return error instanceof TelegramApiException api && api.isClientError();
    }
}
