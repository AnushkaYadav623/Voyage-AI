package com.tripsync.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Update Profile Request DTO.
 *
 * All fields are optional — only provided fields will be updated.
 *
 * EXAMPLE REQUEST BODY:
 * {
 *   "name": "Himanshu T.",
 *   "profileImageUrl": "https://example.com/photo.jpg",
 *   "statusTag": "Ready to roam"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Size(max = 500, message = "Profile image URL must not exceed 500 characters")
    private String profileImageUrl;

    @Size(max = 48, message = "Status tag must not exceed 48 characters")
    private String statusTag;
}
