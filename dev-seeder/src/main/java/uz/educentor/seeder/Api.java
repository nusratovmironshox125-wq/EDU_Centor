package uz.educentor.seeder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Small REST helper: unwraps {@code ApiResponse.data}, retries busy or starting services, and can keep retrying
 * a call whose data has not reached the service through Kafka yet.
 */
@Slf4j
public class Api {

    private static final int TRIES = 5;
    private static final Duration PAUSE = Duration.ofSeconds(2);
    private static final int UNAUTHORIZED = 401;
    private static final int TOO_MANY_REQUESTS = 429;
    private static final int SERVER_ERROR = 500;

    private final RestClient http;
    private final ObjectMapper objectMapper;
    private final Duration patience;

    public Api(RestClient http, ObjectMapper objectMapper, Duration patience) {
        this.http = http;
        this.objectMapper = objectMapper;
        this.patience = patience;
    }

    public JsonNode get(String url, String token) {
        return call(HttpMethod.GET, url, token, null, Map.of());
    }

    public JsonNode post(String url, String token, Object body) {
        return call(HttpMethod.POST, url, token, body, Map.of());
    }

    public JsonNode post(String url, String token, Object body, Map<String, String> headers) {
        return call(HttpMethod.POST, url, token, body, headers);
    }

    public JsonNode put(String url, String token, Object body) {
        return call(HttpMethod.PUT, url, token, body, Map.of());
    }

    /**
     * For calls that need data another service sends through Kafka (a user that academic-service has not seen
     * yet, an enrollment that learning-service does not know yet): retries 4xx answers until {@code patience}.
     */
    public JsonNode eventually(HttpMethod method, String url, String token, Object body) {
        Instant until = Instant.now().plus(patience);
        while (true) {
            try {
                return call(method, url, token, body, Map.of());
            } catch (ApiException ex) {
                if (ex.status() == UNAUTHORIZED || Instant.now().isAfter(until)) {
                    throw ex;
                }
                log.debug("{} {} not ready yet ({}), retrying", method, url, ex.status());
                sleep(PAUSE);
            }
        }
    }

    private JsonNode call(HttpMethod method, String url, String token, Object body, Map<String, String> headers) {
        ApiException last = null;
        for (int attempt = 1; attempt <= TRIES; attempt++) {
            try {
                Response response = exchange(method, url, token, body, headers);
                if (response.status() < 300) {
                    return response.data();
                }
                last = new ApiException(method + " " + url, response.status(), response.message());
                if (response.status() != TOO_MANY_REQUESTS && response.status() < SERVER_ERROR) {
                    throw last;
                }
            } catch (ResourceAccessException ex) {
                last = new ApiException(method + " " + url, 0, "service unreachable: " + ex.getMessage());
            }
            sleep(PAUSE.multipliedBy(attempt));
        }
        throw last;
    }

    private Response exchange(HttpMethod method, String url, String token, Object body, Map<String, String> headers) {
        RestClient.RequestBodySpec request = http.method(method).uri(url).headers(h -> {
            if (token != null) {
                h.setBearerAuth(token);
            }
            headers.forEach(h::set);
        });
        if (body instanceof MultiValueMap<?, ?> form) {
            request.contentType(MediaType.MULTIPART_FORM_DATA).body(form);
        } else if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.exchange((req, res) -> {
            byte[] bytes = res.getBody().readAllBytes();
            JsonNode json = parse(bytes, res.getHeaders());
            return new Response(res.getStatusCode().value(),
                    json == null ? null : json.get("data"),
                    json == null || json.get("message") == null ? new String(bytes) : json.get("message").asText());
        });
    }

    private JsonNode parse(byte[] bytes, HttpHeaders headers) {
        if (bytes.length == 0 || !MediaType.APPLICATION_JSON.isCompatibleWith(headers.getContentType())) {
            return null;
        }
        try {
            return objectMapper.readTree(bytes);
        } catch (IOException ex) {
            return null;
        }
    }

    static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", ex);
        }
    }

    private record Response(int status, JsonNode data, String message) {
    }

    public static class ApiException extends RuntimeException {

        private final int status;

        public ApiException(String call, int status, String message) {
            super(call + " -> " + status + ": " + message);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }
}
