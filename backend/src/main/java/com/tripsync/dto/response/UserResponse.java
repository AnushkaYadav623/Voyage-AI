package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * User Response DTO for TripSync AI.
 *
 * WHAT THIS DOES:
 * This is what we send back to the frontend when it asks for user information.
 * It EXCLUDES sensitive fields like password.
 *
 * WHY USE A DTO INSTEAD OF THE ENTITY:
 * - The User entity has the password field — we must NEVER send that to the client.
 * - DTOs let us control exactly which fields the frontend receives.
 * - Decouples the API contract from the database schema.
 * - If we add a column to the users table, the API doesn't change unless we update this DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private String profileImageUrl;
    private String statusTag;
    private LocalDateTime createdAt;
}
