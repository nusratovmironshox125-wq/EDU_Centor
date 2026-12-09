package uz.educentor.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Uniform response envelope returned by every service.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        List<FieldErrorDetail> errors,
        Instant timestamp
) {

    public static <T> ApiResponse<T> success(String message, T data, Instant timestamp) {
        return new ApiResponse<>(true, message, data, null, timestamp);
    }

    public static <T> ApiResponse<T> failure(String message, List<FieldErrorDetail> errors, Instant timestamp) {
        return new ApiResponse<>(false, message, null, errors, timestamp);
    }
}
