package uz.educentor.common.api;

/**
 * A single validation problem bound to a request field.
 */
public record FieldErrorDetail(String field, String message) {
}
