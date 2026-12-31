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
import java.util.ArrayList;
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
        Trip trip = tripService.findTripOrThrow(tripId);

        List<TripPreference> preferences = preferenceRepository.findByTripId(tripId);
        if (preferences.size() < 2) {
            throw new ResourceNotFoundException("Preferences", "tripId",
                    "Need at least 2 member preferences to analyze conflicts");
        }

        AIConflictRequest aiRequest = buildConflictRequest(trip, preferences);
        AIConflictResponse aiResponse = aiIntegrationService.analyzeConflicts(aiRequest);

        return mapToConflictResponse(tripId, aiResponse);
    }

    // ==================== Helper Methods ====================

    private AIConflictRequest buildConflictRequest(Trip trip, List<TripPreference> preferences) {
        List<AIConflictRequest.ConflictMember> members = preferences.stream()
                .map(preference -> AIConflictRequest.ConflictMember.builder()
                        .memberId(String.valueOf(preference.getUser().getId()))
                        .preference(summarizePreference(preference))
                        .details(preference.getUser().getName())
                        .build())
                .collect(Collectors.toList());
        AIConflictRequest.Conflict conflict = AIConflictRequest.Conflict.builder()
                .conflictId("group-preference-differences")
                .category("group_preferences")
                .description("Review the travel preferences submitted by group members and suggest fair compromises.")
                .members(members)
                .severity("medium")
                .build();
        return AIConflictRequest.builder()
                .tripId(String.valueOf(trip.getId()))
                .groupSize(trip.getGroupSize() == null ? preferences.size() : trip.getGroupSize())
                .currency("INR")
                .conflicts(List.of(conflict))
                .groupPreferencesSummary(trip.getDescription())
                .constraints(List.of())
                .build();
    }

    private String summarizePreference(TripPreference preference) {
        List<String> parts = new ArrayList<>();
        if (preference.getMinBudget() != null || preference.getMaxBudget() != null) {
            parts.add("budget " + preference.getMinBudget() + " to " + preference.getMaxBudget());
        }
        List<String> destinations = preference.getDestinations().stream()
                .map(PreferenceDestination::getDestinationName)
                .collect(Collectors.toList());
        if (!destinations.isEmpty()) parts.add("destinations: " + String.join(", ", destinations));
        List<String> interests = preference.getInterests().stream()
                .map(PreferenceInterest::getInterest)
                .collect(Collectors.toList());
        if (!interests.isEmpty()) parts.add("interests: " + String.join(", ", interests));
        if (preference.getFoodPreferences() != null) parts.add("food: " + preference.getFoodPreferences());
        if (preference.getAccommodationPreferences() != null) {
            parts.add("accommodation: " + preference.getAccommodationPreferences());
        }
        if (preference.getTransportationPreferences() != null) {
            parts.add("transport: " + preference.getTransportationPreferences());
        }
        if (!preference.getDateRanges().isEmpty()) {
            parts.add("availability: " + preference.getDateRanges().stream()
                    .map(range -> range.getStartDate() + " to " + range.getEndDate())
                    .collect(Collectors.joining(", ")));
        }
        return parts.isEmpty() ? "No specific preferences provided" : String.join("; ", parts);
    }

    private ConflictResponse mapToConflictResponse(Long tripId, AIConflictResponse aiResponse) {
        List<ConflictResponse.Conflict> conflicts = aiResponse.getResolutions().stream()
                .map(resolution -> ConflictResponse.Conflict.builder()
                        .type(resolution.getCategory())
                        .description(resolution.getAnalysis())
                        .involvedMembers(resolution.getAlternatives().stream()
                                .flatMap(alternative -> alternative.getAffectedMembers().stream())
                                .distinct()
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());

        List<ConflictResponse.Compromise> compromises = aiResponse.getResolutions().stream()
                .flatMap(resolution -> resolution.getAlternatives().stream()
                        .map(alternative -> ConflictResponse.Compromise.builder()
                                .conflictType(resolution.getCategory())
                                .suggestion(alternative.getTitle() + ": " + alternative.getDescription())
                                .reasoning(resolution.getReasoning())
                                .alternativeOption(String.join(", ", alternative.getTradeOffs()))
                                .build()))
                .collect(Collectors.toList());

        return ConflictResponse.builder()
                .tripId(tripId)
                .conflicts(conflicts)
                .suggestedCompromises(compromises)
                .build();
    }
}
