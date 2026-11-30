package com.tripsync.controller;

import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.DestinationResponse;
import com.tripsync.service.RecommendationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Recommendation Controller — API endpoints for AI destination recommendations.
 *
 * ENDPOINTS:
 * POST /api/trips/{tripId}/recommendations/generate — Generate AI recommendations
 * GET  /api/trips/{tripId}/recommendations          — Get stored recommendations
 * PUT  /api/trips/{tripId}/recommendations/{id}/select — Select a destination
 */
@RestController
@RequestMapping("/api/trips/{tripId}/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<List<DestinationResponse>>> generateRecommendations(
            @PathVariable Long tripId) {
        List<DestinationResponse> recommendations = recommendationService.generateRecommendations(tripId);
        return new ResponseEntity<>(
                ApiResponse.success("AI recommendations generated successfully", recommendations),
                HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DestinationResponse>>> getRecommendations(
            @PathVariable Long tripId) {
        List<DestinationResponse> recommendations = recommendationService.getRecommendations(tripId);
        return ResponseEntity.ok(ApiResponse.success("Recommendations retrieved successfully", recommendations));
    }

    @PutMapping("/{destinationId}/select")
    public ResponseEntity<ApiResponse<DestinationResponse>> selectDestination(
            @PathVariable Long tripId,
            @PathVariable Long destinationId) {
        DestinationResponse selected = recommendationService.selectDestination(tripId, destinationId);
        return ResponseEntity.ok(ApiResponse.success("Destination selected successfully", selected));
    }
}
