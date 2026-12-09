package uz.educentor.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a request conflicts with the current state (duplicates, capacity). Maps to 409.
 */
public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.CONFLICT;
    }
}
