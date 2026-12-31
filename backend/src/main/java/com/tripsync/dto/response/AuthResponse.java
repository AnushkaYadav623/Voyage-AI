package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Authentication Response DTO.
 *
 * WHAT THIS DOES:
 * Returned after successful registration or login.
 * Contains the JWT token that the frontend must store and send
 * in the Authorization header of subsequent requests.
 *
 * EXAMPLE RESPONSE (JSON):
 * {
 *   "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIi...",
 *   "tokenType": "Bearer",
 *   "user": {
 *     "id": 1,
 *     "name": "Himanshu Thakur",
 *     "email": "himanshu@example.com",
 *     "profileImageUrl": null,
 *     "createdAt": "2026-11-29T16:00:00"
 *   }
 * }
 *
 * HOW THE FRONTEND USES THIS:
 * 1. Store the token (e.g., localStorage).
 * 2. For every API call, set the header: Authorization: Bearer <token>
 * 3. Display user info from the 'user' field.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    private String token;

    @Builder.Default
    private String tokenType = "Bearer";

    private UserResponse user;
}
