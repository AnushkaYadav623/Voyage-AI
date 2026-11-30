package com.tripsync.controller;

import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ConflictResponse;
import com.tripsync.service.ConflictResolutionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Conflict Resolution Controller — API endpoint for AI-powered group conflict analysis.
 *
 * ENDPOINTS:
 * POST /api/trips/{tripId}/conflicts/analyze — Analyze group conflicts
 */
@RestController
@RequestMapping("/api/trips/{tripId}/conflicts")
public class ConflictResolutionController {

    private final ConflictResolutionService conflictResolutionService;

    public ConflictResolutionController(ConflictResolutionService conflictResolutionService) {
        this.conflictResolutionService = conflictResolutionService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse<ConflictResponse>> analyzeConflicts(
            @PathVariable Long tripId) {
        ConflictResponse conflicts = conflictResolutionService.analyzeConflicts(tripId);
        return ResponseEntity.ok(ApiResponse.success("Conflict analysis completed", conflicts));
    }
}
