package com.tripsync.controller;

import com.tripsync.dto.request.PreferenceRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.PreferenceResponse;
import com.tripsync.service.PreferenceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Preference Controller — handles travel preference endpoints.
 *
 * ENDPOINTS:
 *   POST /api/trips/{tripId}/preferences      → Submit preferences (first time)
 *   PUT  /api/trips/{tripId}/preferences      → Update existing preferences
 *   GET  /api/trips/{tripId}/preferences      → Get all group preferences
 *   GET  /api/trips/{tripId}/preferences/me   → Get my preferences
 */
@RestController
@RequestMapping("/api/trips/{tripId}/preferences")
public class PreferenceController {

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PreferenceResponse>> submitPreferences(
            @PathVariable Long tripId,
            @Valid @RequestBody PreferenceRequest request) {
        PreferenceResponse preference = preferenceService.submitPreferences(tripId, request);
        return new ResponseEntity<>(
                ApiResponse.success("Preferences submitted successfully", preference),
                HttpStatus.CREATED
        );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<PreferenceResponse>> updatePreferences(
            @PathVariable Long tripId,
            @Valid @RequestBody PreferenceRequest request) {
        PreferenceResponse preference = preferenceService.updatePreferences(tripId, request);
        return ResponseEntity.ok(ApiResponse.success("Preferences updated successfully", preference));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PreferenceResponse>>> getGroupPreferences(
            @PathVariable Long tripId) {
        List<PreferenceResponse> preferences = preferenceService.getGroupPreferences(tripId);
        return ResponseEntity.ok(ApiResponse.success("Group preferences retrieved", preferences));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PreferenceResponse>> getMyPreferences(
            @PathVariable Long tripId) {
        PreferenceResponse preference = preferenceService.getMyPreferences(tripId);
        return ResponseEntity.ok(ApiResponse.success("Your preferences retrieved", preference));
    }
}
