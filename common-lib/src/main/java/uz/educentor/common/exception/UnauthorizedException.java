package uz.educentor.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Credentials or tokens are wrong. Maps to 401.
 */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(message);
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }
}
