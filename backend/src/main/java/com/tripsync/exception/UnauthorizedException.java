package com.tripsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a user is not authenticated or their credentials are invalid.
 *
 * Maps to HTTP 401 Unauthorized.
 *
 * Example usage:
 *   throw new UnauthorizedException("Invalid email or password");
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
