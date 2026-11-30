package com.tripsync.controller;

import com.tripsync.dto.request.CreateTripRequest;
import com.tripsync.dto.request.JoinTripRequest;
import com.tripsync.dto.request.UpdateTripRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.TripResponse;
import com.tripsync.service.TripService;
import com.tripsync.service.TripMemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Trip Controller — CRUD operations for trips and joining via invitation code.
 *
 * ENDPOINTS:
 *   POST   /api/trips           → Create a new trip (creator becomes ADMIN)
 *   GET    /api/trips           → List all trips the current user belongs to
 *   GET    /api/trips/{id}      → Get trip details (members only)
 *   PUT    /api/trips/{id}      → Update trip (admin only)
 *   DELETE /api/trips/{id}      → Delete trip (admin only)
 *   POST   /api/trips/join      → Join a trip using invitation code
 */
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;
    private final TripMemberService tripMemberService;

    public TripController(TripService tripService, TripMemberService tripMemberService) {
        this.tripService = tripService;
        this.tripMemberService = tripMemberService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TripResponse>> createTrip(
            @Valid @RequestBody CreateTripRequest request) {
        TripResponse trip = tripService.createTrip(request);
        return new ResponseEntity<>(ApiResponse.success("Trip created successfully", trip), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TripResponse>>> getMyTrips() {
        List<TripResponse> trips = tripService.getMyTrips();
        return ResponseEntity.ok(ApiResponse.success("Trips retrieved", trips));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TripResponse>> getTripById(@PathVariable Long id) {
        TripResponse trip = tripService.getTripById(id);
        return ResponseEntity.ok(ApiResponse.success("Trip retrieved", trip));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TripResponse>> updateTrip(
            @PathVariable Long id, @Valid @RequestBody UpdateTripRequest request) {
        TripResponse trip = tripService.updateTrip(id, request);
        return ResponseEntity.ok(ApiResponse.success("Trip updated successfully", trip));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTrip(@PathVariable Long id) {
        tripService.deleteTrip(id);
        return ResponseEntity.ok(ApiResponse.success("Trip deleted successfully"));
    }

    @PostMapping("/join")
    public ResponseEntity<ApiResponse<TripResponse>> joinTrip(
            @Valid @RequestBody JoinTripRequest request) {
        TripResponse trip = tripMemberService.joinTrip(request);
        return ResponseEntity.ok(ApiResponse.success("Successfully joined trip", trip));
    }
}
