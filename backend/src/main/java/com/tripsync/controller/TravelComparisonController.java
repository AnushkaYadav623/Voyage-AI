package com.tripsync.controller;

import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.TravelComparisonResponse;
import com.tripsync.service.TravelComparisonService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips/{tripId}/travel-comparisons")
public class TravelComparisonController {

    private final TravelComparisonService comparisonService;

    public TravelComparisonController(TravelComparisonService comparisonService) {
        this.comparisonService = comparisonService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<TravelComparisonResponse>> compare(
            @PathVariable Long tripId,
            @RequestParam(required = false, defaultValue = "Unspecified") String origin) {
        return ResponseEntity.ok(ApiResponse.success(
                "AI travel comparison generated", comparisonService.compare(tripId, origin)));
    }
}
