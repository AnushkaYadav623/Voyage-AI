package com.tripsync.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Standard API Error Response for TripSync AI.
 *
 * WHAT THIS DOES:
 * Provides a consistent error format for ALL errors returned by the backend.
 * Used by the GlobalExceptionHandler to format error responses.
 *
 * FORMAT:
 * {
 *   "success": false,
 *   "message": "User not found with id: 5",
 *   "status": 404,
 *   "errors": {                       ← only present for validation errors
 *     "email": "must be a valid email",
 *     "name": "must not be blank"
 *   }
 * }
 *
 * WHY A SEPARATE ERROR DTO:
 * - Errors have a 'status' field that success responses don't need.
 * - Validation errors have a 'errors' map with field-level details.
 * - Keeps the success and error response structures cleanly separated.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // Don't include null fields (e.g., 'errors' when not a validation error)
public class ErrorResponse {

    private boolean success;
    private String message;
    private int status;
    private Map<String, String> errors;
}
