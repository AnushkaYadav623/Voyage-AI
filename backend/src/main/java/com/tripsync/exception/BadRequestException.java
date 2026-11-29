package com.tripsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a client sends an invalid or malformed request.
 *
 * Maps to HTTP 400 Bad Request.
 *
 * Example usage:
 *   throw new BadRequestException("Start date must be before end date");
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
