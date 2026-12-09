package uz.educentor.common.security;

import org.springframework.security.core.AuthenticationException;

/**
 * The bearer token is missing, malformed, expired or signed with another key.
 */
public class InvalidTokenException extends AuthenticationException {

    public InvalidTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
