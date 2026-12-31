package com.tripsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a user tries to access a resource or perform an action
 * they don't have permission for.
 *
 * Maps to HTTP 403 Forbidden.
 *
 * Example usage:
 *   throw new AccessDeniedException("Only trip admin can remove members");
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
