package uz.educentor.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for expected domain errors. Maps to 400 unless a subclass says otherwise.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }
}
