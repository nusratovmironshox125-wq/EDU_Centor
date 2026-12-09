package uz.educentor.notification.telegram.client;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Calls {@code sendMessage} of the Bot API. The token is part of the URL, so it is never logged here.
 */
public class HttpTelegramClient implements TelegramClient {

    private final RestClient restClient;

    public HttpTelegramClient(RestClient.Builder builder, String apiUrl, String botToken) {
        this.restClient = builder.baseUrl(apiUrl + "/bot" + botToken).build();
    }

    @Override
    public boolean sendMessage(long chatId, String text) {
        restClient.post().uri("/sendMessage")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("chat_id", chatId, "text", text))
                .retrieve()
                .toBodilessEntity();
        return true;
    }
}
