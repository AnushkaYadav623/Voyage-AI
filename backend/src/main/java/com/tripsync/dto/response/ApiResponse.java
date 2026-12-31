package com.tripsync.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standard API Success Response wrapper for TripSync AI.
 *
 * WHAT THIS DOES:
 * Wraps every successful API response in a consistent format so the
 * frontend always knows what to expect.
 *
 * FORMAT:
 * {
 *   "success": true,
 *   "message": "Trip created successfully",
 *   "data": { ... }    ← the actual payload (can be any object)
 * }
 *
 * WHY USE A WRAPPER:
 * - Consistent structure for the frontend to parse.
 * - Easy to distinguish success from error responses.
 * - Can carry a human-readable message alongside the data.
 *
 * The generic type <T> allows this to wrap any kind of data:
 *   ApiResponse<UserResponse>, ApiResponse<List<TripResponse>>, etc.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) // Don't include null fields in JSON
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;

    /**
     * Convenience factory method for success responses.
     * Usage: ApiResponse.success("User created", userResponse);
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .build();
    }

    /**
     * Convenience factory method for success responses without data.
     * Usage: ApiResponse.success("Trip deleted successfully");
     */
    public static <T> ApiResponse<T> success(String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .build();
    }
}
