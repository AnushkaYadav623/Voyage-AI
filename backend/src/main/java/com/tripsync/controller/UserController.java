package com.tripsync.controller;

import com.tripsync.dto.request.UpdateProfileRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.UserResponse;
import com.tripsync.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * User Controller — handles user profile endpoints.
 *
 * ENDPOINTS:
 *   GET  /api/users/me       → Get current user's profile
 *   PUT  /api/users/profile   → Update current user's profile
 *
 * Both endpoints are PROTECTED (require valid JWT token).
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * GET /api/users/me
     * Returns the profile of the currently logged-in user.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        UserResponse user = userService.getCurrentUserProfile();
        return ResponseEntity.ok(ApiResponse.success("User profile retrieved", user));
    }

    /**
     * PUT /api/users/profile
     * Update the current user's name, profile image URL, and status tag.
     */
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request) {
        UserResponse updatedUser = userService.updateProfile(request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", updatedUser));
    }
}
