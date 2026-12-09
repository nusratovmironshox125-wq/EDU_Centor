package uz.educentor.common.api;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Builds {@link ApiResponse} instances with a timestamp taken from the injected {@link Clock}.
 */
@RequiredArgsConstructor
public class ResponseFactory {

    public static final String DEFAULT_SUCCESS_MESSAGE = "OK";

    private final Clock clock;

    public <T> ApiResponse<T> ok(T data) {
        return ApiResponse.success(DEFAULT_SUCCESS_MESSAGE, data, now());
    }

    public <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.success(message, data, now());
    }

    public ApiResponse<Void> error(String message) {
        return ApiResponse.failure(message, null, now());
    }

    public ApiResponse<Void> error(String message, List<FieldErrorDetail> errors) {
        return ApiResponse.failure(message, errors, now());
    }

    private Instant now() {
        return Instant.now(clock);
    }
}
