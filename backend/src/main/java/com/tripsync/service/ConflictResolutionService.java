package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.ConflictResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    private final TripMemberRepository tripMemberRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;

    public ConflictResolutionService(TripPreferenceRepository preferenceRepository,
                                     TripMemberRepository tripMemberRepository,
                                     AIIntegrationService aiIntegrationService,
                                     TripService tripService) {
        this.preferenceRepository = preferenceRepository;
        this.tripMemberRepository = tripMemberRepository;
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

        int groupSize = tripMemberRepository.findByTripId(tripId).size();
        if (groupSize < 2) {
            throw new BadRequestException("At least two trip members are required to analyze conflicts");
        }
        AIConflictRequest aiRequest = buildConflictRequest(tripId, groupSize, preferences);
        if (aiRequest.getConflicts().isEmpty()) {
            return ConflictResponse.builder()
                    .tripId(tripId)
                    .conflicts(List.of())
                    .suggestedCompromises(List.of())
                    .build();
        }
        AIConflictResponse aiResponse = aiIntegrationService.analyzeConflicts(aiRequest);

        return mapToConflictResponse(tripId, aiResponse);
    }

    // ==================== Helper Methods ====================

    private AIConflictRequest buildConflictRequest(
            Long tripId, int groupSize, List<TripPreference> preferences) {
        List<AIConflictRequest.Conflict> conflicts = new ArrayList<>();

        BigDecimal highestMinimum = preferences.stream()
                .map(TripPreference::getMinBudget)
                .filter(value -> value != null)
                .max(BigDecimal::compareTo)
                .orElse(null);
        BigDecimal lowestMaximum = preferences.stream()
                .map(TripPreference::getMaxBudget)
                .filter(value -> value != null)
                .min(BigDecimal::compareTo)
                .orElse(null);
        if (highestMinimum != null && lowestMaximum != null && highestMinimum.compareTo(lowestMaximum) > 0) {
            List<AIConflictRequest.Member> members = preferences.stream()
                    .filter(preference -> preference.getMinBudget() != null || preference.getMaxBudget() != null)
                    .map(preference -> AIConflictRequest.Member.builder()
                            .memberId(String.valueOf(preference.getUser().getId()))
                            .preference("Budget range: " + formatBudget(preference.getMinBudget())
                                    + " to " + formatBudget(preference.getMaxBudget()) + " INR")
                            .details(preference.getUser().getName())
                            .build())
                    .collect(Collectors.toList());
            if (members.size() >= 2) {
                conflicts.add(AIConflictRequest.Conflict.builder()
                        .conflictId("budget-" + tripId)
                        .category("budget")
                        .description("Member budget ranges do not overlap.")
                        .members(members)
                        .severity("high")
                        .build());
            }
        }

        List<List<String>> destinationChoices = preferences.stream()
                .map(preference -> preference.getDestinations().stream()
                        .map(PreferenceDestination::getDestinationName)
                        .filter(value -> value != null && !value.isBlank())
                        .distinct()
                        .collect(Collectors.toList()))
                .filter(destinations -> !destinations.isEmpty())
                .collect(Collectors.toList());
        Set<String> commonDestinations = destinationChoices.isEmpty()
                ? Set.of() : new HashSet<>(destinationChoices.get(0));
        destinationChoices.stream().skip(1).forEach(commonDestinations::retainAll);
        if (destinationChoices.size() >= 2 && commonDestinations.isEmpty()) {
            List<AIConflictRequest.Member> members = new ArrayList<>();
            for (TripPreference preference : preferences) {
                List<String> destinations = preference.getDestinations().stream()
                        .map(PreferenceDestination::getDestinationName)
                        .filter(value -> value != null && !value.isBlank())
                        .distinct()
                        .collect(Collectors.toList());
                if (!destinations.isEmpty()) {
                    members.add(AIConflictRequest.Member.builder()
                            .memberId(String.valueOf(preference.getUser().getId()))
                            .preference("Preferred destinations: " + String.join(", ", destinations))
                            .details(preference.getUser().getName())
                            .build());
                }
            }
            if (members.size() >= 2) {
                conflicts.add(AIConflictRequest.Conflict.builder()
                        .conflictId("destination-" + tripId)
                        .category("destination")
                        .description("Members selected different destination preferences.")
                        .members(members)
                        .severity("medium")
                        .build());
            }
        }

        return AIConflictRequest.builder()
                .tripId(String.valueOf(tripId))
                .groupSize(groupSize)
                .currency("INR")
                .conflicts(conflicts)
                .groupPreferencesSummary(groupSize + " trip members, "
                        + preferences.size() + " submitted preferences.")
                .constraints(List.of())
                .build();
    }

    private String formatBudget(BigDecimal budget) {
        return budget == null ? "unspecified" : budget.toPlainString();
    }

    private ConflictResponse mapToConflictResponse(Long tripId, AIConflictResponse aiResponse) {
        List<ConflictResponse.Conflict> conflicts = aiResponse.getResolutions().stream()
                .map(resolution -> ConflictResponse.Conflict.builder()
                        .type(resolution.getCategory())
                        .description(resolution.getAnalysis() + " Root cause: " + resolution.getUnderlyingReason())
                        .severity("MEDIUM")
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
