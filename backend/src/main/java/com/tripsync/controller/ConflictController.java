package com.tripsync.controller;

import com.tripsync.dto.request.CreateConflictRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ConflictRecordResponse;
import com.tripsync.service.ConflictService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/conflicts")
public class ConflictController {

    private final ConflictService conflictService;

    public ConflictController(ConflictService conflictService) {
        this.conflictService = conflictService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ConflictRecordResponse>>> getConflicts(
            @PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Trip conflicts retrieved", conflictService.getConflicts(tripId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ConflictRecordResponse>> createConflict(
            @PathVariable Long tripId,
            @Valid @RequestBody CreateConflictRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Conflict raised successfully", conflictService.createConflict(tripId, request)));
    }
}
