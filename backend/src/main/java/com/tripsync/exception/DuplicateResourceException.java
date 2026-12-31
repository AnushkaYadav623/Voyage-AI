package com.tripsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a user tries to create a resource that already exists.
 *
 * Maps to HTTP 409 Conflict.
 *
 * Example usage:
 *   throw new DuplicateResourceException("User", "email", "test@example.com");
 *   → "User already exists with email: 'test@example.com'"
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s already exists with %s: '%s'", resourceName, fieldName, fieldValue));
    }
}
