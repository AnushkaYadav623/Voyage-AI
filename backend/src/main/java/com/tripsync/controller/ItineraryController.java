package com.tripsync.controller;

import com.tripsync.dto.request.ItineraryGenerateRequest;
import com.tripsync.dto.request.ItineraryModifyRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ItineraryResponse;
import com.tripsync.service.ItineraryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Itinerary Controller — API endpoints for AI-generated trip itineraries.
 *
 * ENDPOINTS:
 * POST /api/trips/{tripId}/itineraries/generate                — Generate itinerary
 * GET  /api/trips/{tripId}/itineraries                          — Get all versions
 * GET  /api/trips/{tripId}/itineraries/{id}                     — Get specific itinerary
 * POST /api/trips/{tripId}/itineraries/{id}/modify              — Modify (new version)
 * GET  /api/trips/{tripId}/itineraries/compare?v1=1&v2=2        — Compare versions
 */
@RestController
@RequestMapping("/api/trips/{tripId}/itineraries")
public class ItineraryController {

    private final ItineraryService itineraryService;

    public ItineraryController(ItineraryService itineraryService) {
        this.itineraryService = itineraryService;
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<ItineraryResponse>> generateItinerary(
            @PathVariable Long tripId,
            @Valid @RequestBody(required = false) ItineraryGenerateRequest request) {
        ItineraryResponse itinerary = itineraryService.generateItinerary(
                tripId, request == null ? null : request.getDestination());
        return new ResponseEntity<>(
                ApiResponse.success("Itinerary generated successfully", itinerary),
                HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ItineraryResponse>>> getItineraries(
            @PathVariable Long tripId) {
        List<ItineraryResponse> itineraries = itineraryService.getItineraries(tripId);
        return ResponseEntity.ok(ApiResponse.success("Itineraries retrieved successfully", itineraries));
    }

    @GetMapping("/{itineraryId}")
    public ResponseEntity<ApiResponse<ItineraryResponse>> getItinerary(
            @PathVariable Long tripId,
            @PathVariable Long itineraryId) {
        ItineraryResponse itinerary = itineraryService.getItineraryById(tripId, itineraryId);
        return ResponseEntity.ok(ApiResponse.success("Itinerary retrieved successfully", itinerary));
    }

    @PostMapping("/{itineraryId}/modify")
    public ResponseEntity<ApiResponse<ItineraryResponse>> modifyItinerary(
            @PathVariable Long tripId,
            @PathVariable Long itineraryId,
            @RequestBody ItineraryModifyRequest request) {
        ItineraryResponse modified = itineraryService.modifyItinerary(tripId, itineraryId, request);
        return new ResponseEntity<>(
                ApiResponse.success("Itinerary modified successfully (new version created)", modified),
                HttpStatus.CREATED);
    }

    @GetMapping("/compare")
    public ResponseEntity<ApiResponse<Map<String, Object>>> compareVersions(
            @PathVariable Long tripId,
            @RequestParam("v1") Integer version1,
            @RequestParam("v2") Integer version2) {
        Map<String, Object> comparison = itineraryService.compareVersions(tripId, version1, version2);
        return ResponseEntity.ok(ApiResponse.success("Version comparison retrieved", comparison));
    }
}
