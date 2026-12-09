package uz.educentor.notification.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.ZoneId;

/**
 * @param zone        time zone used in message texts
 * @param linkCodeTtl how long a Telegram link code is valid
 */
@Validated
@ConfigurationProperties(prefix = "educentor.notification")
public record NotificationProperties(
        @NotNull ZoneId zone,
        @NotNull Duration linkCodeTtl,
        @Valid @NotNull Executor executor,
        @Valid @NotNull Telegram telegram,
        @Valid @NotNull Email email
) {

    public record Executor(int coreSize, int maxSize, int queueCapacity) {
    }

    /**
     * @param botToken      empty: messages are only logged
     * @param webhookSecret value Telegram sends in {@code X-Telegram-Bot-Api-Secret-Token}; empty disables the webhook
     */
    public record Telegram(String botToken, String botUsername, String webhookSecret, @NotNull String apiUrl) {

        public boolean enabled() {
            return botToken != null && !botToken.isBlank();
        }

        public boolean webhookEnabled() {
            return webhookSecret != null && !webhookSecret.isBlank();
        }
    }

    public record Email(@NotNull String from) {
    }
}
