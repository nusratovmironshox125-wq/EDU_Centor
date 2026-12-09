package uz.educentor.notification.telegram.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Map;

/**
 * Calls {@code sendMessage} of the Bot API. The token is part of the URL, so errors are rethrown without the
 * original message (which contains the URL) and the token never reaches logs or the database.
 * Transient failures are retried and a failing Bot API is cut off by a circuit breaker ({@code telegram}).
 */
public class HttpTelegramClient implements TelegramClient {

    public static final String RESILIENCE_NAME = "telegram";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;

    public HttpTelegramClient(RestClient.Builder builder, String apiUrl, String botToken) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = builder.baseUrl(apiUrl + "/bot" + botToken).requestFactory(requestFactory).build();
    }

    @Override
    @Retry(name = RESILIENCE_NAME)
    @CircuitBreaker(name = RESILIENCE_NAME)
    public boolean sendMessage(long chatId, String text) {
        try {
            restClient.post().uri("/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientResponseException ex) {
            throw new TelegramApiException("Telegram API answered " + ex.getStatusCode().value(),
                    ex.getStatusCode().is4xxClientError());
        } catch (RestClientException ex) {
            throw new TelegramApiException("Telegram API is unreachable (" + ex.getClass().getSimpleName() + ")",
                    false);
        }
    }
}
