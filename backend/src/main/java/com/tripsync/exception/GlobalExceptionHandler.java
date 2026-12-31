package com.tripsync.exception;

import com.tripsync.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Global Exception Handler for TripSync AI.
 *
 * WHAT THIS DOES:
 * Catches exceptions thrown anywhere in the application and converts them
 * into consistent, user-friendly JSON error responses.
 *
 * WHY THIS IS IMPORTANT:
 * Without this, Spring Boot would return default HTML error pages or inconsistent
 * JSON. This ensures every error follows the same format:
 * {
 *   "success": false,
 *   "message": "User not found with id: 5",
 *   "status": 404,
 *   "errors": {}
 * }
 *
 * HOW IT WORKS:
 * - @RestControllerAdvice: Tells Spring this class handles exceptions globally.
 * - @ExceptionHandler: Each method handles a specific exception type.
 * - Spring automatically routes thrown exceptions to the matching handler.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles ResourceNotFoundException → 404 Not Found
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        logger.warn("Resource not found: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.NOT_FOUND.value(), null);
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    /**
     * Handles BadRequestException → 400 Bad Request
     */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
        logger.warn("Bad request: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.BAD_REQUEST.value(), null);
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles DuplicateResourceException → 409 Conflict
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(DuplicateResourceException ex) {
        logger.warn("Duplicate resource: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.CONFLICT.value(), null);
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    /**
     * Handles UnauthorizedException → 401 Unauthorized
     */
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException ex) {
        logger.warn("Unauthorized: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.UNAUTHORIZED.value(), null);
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    /**
     * Handles AccessDeniedException → 403 Forbidden
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        logger.warn("Access denied: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.FORBIDDEN.value(), null);
        return new ResponseEntity<>(error, HttpStatus.FORBIDDEN);
    }

    /**
     * Handles AIServiceException → 502 Bad Gateway
     */
    @ExceptionHandler(AIServiceException.class)
    public ResponseEntity<ErrorResponse> handleAIServiceException(AIServiceException ex) {
        logger.error("AI service error: {}", ex.getMessage(), ex);
        ErrorResponse error = new ErrorResponse(false, ex.getMessage(), HttpStatus.BAD_GATEWAY.value(), null);
        return new ResponseEntity<>(error, HttpStatus.BAD_GATEWAY);
    }

    /**
     * Handles validation errors from @Valid annotations on DTOs → 400 Bad Request
     *
     * When a request DTO has validation annotations like @NotBlank, @Email, @Size, etc.,
     * and the client sends invalid data, Spring throws MethodArgumentNotValidException.
     * This handler extracts each field error and returns them in a readable format.
     *
     * Example response:
     * {
     *   "success": false,
     *   "message": "Validation failed",
     *   "status": 400,
     *   "errors": {
     *     "email": "must be a valid email address",
     *     "name": "must not be blank"
     *   }
     * }
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        logger.warn("Validation failed: {}", fieldErrors);
        ErrorResponse error = new ErrorResponse(false, "Validation failed", HttpStatus.BAD_REQUEST.value(), fieldErrors);
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Catch-all handler for any unexpected exceptions → 500 Internal Server Error
     *
     * This prevents stack traces from leaking to the client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        logger.error("Unexpected error: {}", ex.getMessage(), ex);
        ErrorResponse error = new ErrorResponse(
                false,
                "An unexpected error occurred. Please try again later.",
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                null
        );
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
