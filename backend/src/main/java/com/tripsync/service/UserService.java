package com.tripsync.service;

import com.tripsync.dto.request.UpdateProfileRequest;
import com.tripsync.dto.response.UserResponse;
import com.tripsync.entity.User;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * User Service — handles user profile operations.
 *
 * HOW getCurrentUserId() WORKS:
 * The JwtAuthenticationFilter sets the userId (Long) as the principal
 * in the SecurityContext. We retrieve it here to identify the logged-in user.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Get the currently authenticated user's ID from the security context.
     */
    public Long getCurrentUserId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * Get the currently authenticated user entity.
     */
    public User getCurrentUser() {
        Long userId = getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    /**
     * Get the current user's profile as a response DTO.
     */
    public UserResponse getCurrentUserProfile() {
        User user = getCurrentUser();
        return mapToUserResponse(user);
    }

    /**
     * Update the current user's profile.
     * Only updates fields that are provided (non-null, non-empty).
     */
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = getCurrentUser();

        if (StringUtils.hasText(request.getName())) {
            user.setName(request.getName());
        }
        if (request.getProfileImageUrl() != null) {
            String profileImageUrl = request.getProfileImageUrl().trim();
            user.setProfileImageUrl(profileImageUrl.isEmpty() ? null : profileImageUrl);
        }
        if (request.getStatusTag() != null) {
            String statusTag = request.getStatusTag().trim();
            user.setStatusTag(statusTag.isEmpty() ? null : statusTag);
        }

        User updatedUser = userRepository.save(user);
        return mapToUserResponse(updatedUser);
    }

    /**
     * Find a user by ID, or throw ResourceNotFoundException.
     */
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .profileImageUrl(user.getProfileImageUrl())
                .statusTag(user.getStatusTag())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
