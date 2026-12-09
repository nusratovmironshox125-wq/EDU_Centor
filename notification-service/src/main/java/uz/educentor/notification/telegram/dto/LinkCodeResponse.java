package uz.educentor.notification.telegram.dto;

import java.time.Instant;

/**
 * @param deepLink {@code https://t.me/<bot>?start=<code>} when the bot name is configured, else null
 */
public record LinkCodeResponse(String code, Instant expiresAt, String deepLink, boolean linked) {
}
