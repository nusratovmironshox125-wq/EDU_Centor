package uz.educentor.notification.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import uz.educentor.notification.telegram.client.HttpTelegramClient;
import uz.educentor.notification.telegram.client.LoggingTelegramClient;
import uz.educentor.notification.telegram.client.TelegramClient;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class TelegramConfig {

    @Bean
    @ConditionalOnMissingBean
    TelegramClient telegramClient(NotificationProperties properties, RestClient.Builder builder) {
        NotificationProperties.Telegram telegram = properties.telegram();
        if (!telegram.enabled()) {
            log.warn("TELEGRAM_BOT_TOKEN is not set: Telegram messages are only logged");
            return new LoggingTelegramClient();
        }
        return new HttpTelegramClient(builder, telegram.apiUrl(), telegram.botToken());
    }
}
