package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.ConflictResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Conflict Resolution Service — detects group disagreements and suggests compromises.
 *
 * FLOW:
 * 1. Gather all member preferences for the trip.
 * 2. Send to AI service for conflict detection.
 * 3. AI identifies: budget mismatches, date conflicts, destination disagreements, etc.
 * 4. AI suggests compromises: alternative destinations, flexible dates, budget adjustments.
 * 5. Return structured conflict report to the frontend.
 */
@Service
public class ConflictResolutionService {

    private static final Logger logger = LoggerFactory.getLogger(ConflictResolutionService.class);

    private final TripPreferenceRepository preferenceRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;

    public ConflictResolutionService(TripPreferenceRepository preferenceRepository,
                                     AIIntegrationService aiIntegrationService,
                                     TripService tripService) {
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
    }

    /**
     * Analyze group conflicts for a trip using AI.
     */
    public ConflictResponse analyzeConflicts(Long tripId) {
        tripService.validateMembership(tripId);
        tripService.findTripOrThrow(tripId);

        List<TripPreference> preferences = preferenceRepository.findByTripId(tripId);
        if (preferences.size() < 2) {
            throw new ResourceNotFoundException("Preferences", "tripId",
                    "Need at least 2 member preferences to analyze conflicts");
        }

        AIConflictRequest aiRequest = buildConflictRequest(tripId, preferences);
        AIConflictResponse aiResponse = aiIntegrationService.analyzeConflicts(aiRequest);

        return mapToConflictResponse(tripId, aiResponse);
    }

    // ==================== Helper Methods ====================

    private AIConflictRequest buildConflictRequest(Long tripId, List<TripPreference> preferences) {
        List<AIConflictRequest.MemberPreferenceSummary> summaries = preferences.stream()
                .map(pref -> AIConflictRequest.MemberPreferenceSummary.builder()
                        .userId(pref.getUser().getId())
                        .userName(pref.getUser().getName())
                        .minBudget(pref.getMinBudget())
                        .maxBudget(pref.getMaxBudget())
                        .destinations(pref.getDestinations().stream()
                                .map(PreferenceDestination::getDestinationName)
                                .collect(Collectors.toList()))
                        .interests(pref.getInterests().stream()
                                .map(PreferenceInterest::getInterest)
                                .collect(Collectors.toList()))
                        .foodPreferences(pref.getFoodPreferences())
                        .accommodationPreferences(pref.getAccommodationPreferences())
                        .transportationPreferences(pref.getTransportationPreferences())
                        .availableDateRanges(pref.getDateRanges().stream()
                                .map(dr -> dr.getStartDate() + " to " + dr.getEndDate())
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());

        return AIConflictRequest.builder()
                .tripId(tripId)
                .memberPreferences(summaries)
                .build();
    }

    private ConflictResponse mapToConflictResponse(Long tripId, AIConflictResponse aiResponse) {
        List<ConflictResponse.Conflict> conflicts = aiResponse.getConflicts().stream()
                .map(c -> ConflictResponse.Conflict.builder()
                        .type(c.getType())
                        .description(c.getDescription())
                        .severity(c.getSeverity())
                        .involvedMembers(c.getInvolvedMembers())
                        .build())
                .collect(Collectors.toList());

        List<ConflictResponse.Compromise> compromises = aiResponse.getCompromises().stream()
                .map(c -> ConflictResponse.Compromise.builder()
                        .conflictType(c.getConflictType())
                        .suggestion(c.getSuggestion())
                        .reasoning(c.getReasoning())
                        .alternativeOption(c.getAlternativeOption())
                        .build())
                .collect(Collectors.toList());

        return ConflictResponse.builder()
                .tripId(tripId)
                .conflicts(conflicts)
                .suggestedCompromises(compromises)
                .build();
    }
}
