package com.tripsync.controller;

import com.tripsync.dto.request.ItineraryProposalRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ItineraryProposalResponse;
import com.tripsync.service.ItineraryProposalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/itinerary/proposals")
public class ItineraryProposalController {

    private final ItineraryProposalService proposalService;

    public ItineraryProposalController(ItineraryProposalService proposalService) {
        this.proposalService = proposalService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ItineraryProposalResponse>>> getProposals(
            @PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Itinerary proposals retrieved", proposalService.getProposals(tripId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ItineraryProposalResponse>> createProposal(
            @PathVariable Long tripId,
            @Valid @RequestBody ItineraryProposalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Itinerary proposal submitted", proposalService.createProposal(tripId, request)));
    }

    @PostMapping("/{proposalId}/approve")
    public ResponseEntity<ApiResponse<ItineraryProposalResponse>> approve(
            @PathVariable Long tripId, @PathVariable Long proposalId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Itinerary proposal approval recorded",
                proposalService.approve(tripId, proposalId)));
    }

    @PostMapping("/{proposalId}/reject")
    public ResponseEntity<ApiResponse<ItineraryProposalResponse>> reject(
            @PathVariable Long tripId, @PathVariable Long proposalId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Itinerary proposal rejected",
                proposalService.reject(tripId, proposalId)));
    }
}
