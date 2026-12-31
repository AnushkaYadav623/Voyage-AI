package com.tripsync.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when the Python FastAPI AI service is unreachable or returns an error.
 *
 * Maps to HTTP 502 Bad Gateway.
 *
 * Example usage:
 *   throw new AIServiceException("AI service is unavailable");
 *   throw new AIServiceException("AI service returned invalid response", cause);
 */
@ResponseStatus(HttpStatus.BAD_GATEWAY)
public class AIServiceException extends RuntimeException {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
