package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.ConflictResponse;
import com.tripsync.entity.*;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.repository.ConflictRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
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
    private final ConflictRepository conflictRepository;
    private final UserService userService;
    private final TripEventPublisher tripEventPublisher;

    public ConflictResolutionService(TripPreferenceRepository preferenceRepository,
                                     AIIntegrationService aiIntegrationService,
                                     TripService tripService,
                                     ConflictRepository conflictRepository,
                                     UserService userService,
                                     TripEventPublisher tripEventPublisher) {
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
        this.conflictRepository = conflictRepository;
        this.userService = userService;
        this.tripEventPublisher = tripEventPublisher;
    }

    /**
     * Analyze group conflicts for a trip using AI.
     */
    @Transactional
    public ConflictResponse analyzeConflicts(Long tripId) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        List<TripPreference> preferences = preferenceRepository.findByTripId(tripId);
        if (preferences.size() < 2) {
            return ConflictResponse.builder()
                    .tripId(tripId)
                    .conflicts(List.of())
                    .suggestedCompromises(List.of())
                    .build();
        }

        AIConflictRequest aiRequest = buildConflictRequest(trip, preferences);
        if (aiRequest.getConflicts().isEmpty()) {
            return ConflictResponse.builder()
                    .tripId(tripId)
                    .conflicts(List.of())
                    .suggestedCompromises(List.of())
                    .build();
        }
        AIConflictResponse aiResponse = aiIntegrationService.analyzeConflicts(aiRequest);
        persistAiConflicts(trip, aiResponse);
        if (aiResponse.getResolutions() != null && !aiResponse.getResolutions().isEmpty()) {
            tripEventPublisher.publish(tripId, TripEventType.CONFLICT_UPDATED, null);
        }

        return mapToConflictResponse(tripId, aiResponse);
    }

    // ==================== Helper Methods ====================

    private AIConflictRequest buildConflictRequest(Trip trip, List<TripPreference> preferences) {
        List<AIConflictRequest.Conflict> conflicts = new ArrayList<>();
        addDifferenceConflict(conflicts, "budget", "Compare member budget ranges.", preferences,
                preference -> preference.getBudgetMin() + " to " + preference.getBudgetMax());
        addDifferenceConflict(conflicts, "location", "Compare preferred destinations.", preferences,
                preference -> preference.getPreferredDestinations().stream()
                        .map(PreferenceDestination::getDestinationName)
                        .collect(Collectors.joining(", ")));
        addDifferenceConflict(conflicts, "dates", "Compare member availability.", preferences,
                this::summarizeAvailability);
        addDifferenceConflict(conflicts, "activity", "Compare interests and preferred activities.", preferences,
                preference -> {
                    List<String> activities = new ArrayList<>(preference.getActivities());
                    activities.addAll(preference.getInterests().stream()
                            .map(PreferenceInterest::getInterest).toList());
                    activities.addAll(splitPreferences(preference.getFoodPreferences()).stream()
                            .map(food -> "food: " + food).toList());
                    activities.addAll(splitPreferences(preference.getShoppingPreferences()).stream()
                            .map(item -> "shopping: " + item).toList());
                    if (preference.isNeedsAloneTime()) activities.add("needs alone time");
                    return String.join(", ", activities);
                });

        return AIConflictRequest.builder()
                .tripId(String.valueOf(trip.getId()))
                .groupSize(trip.getGroupSize() == null ? preferences.size() : trip.getGroupSize())
                .currency("INR")
                .conflicts(conflicts)
                .groupPreferencesSummary(trip.getDescription())
                .constraints(List.of())
                .build();
    }

    private void addDifferenceConflict(List<AIConflictRequest.Conflict> conflicts, String category,
                                       String description, List<TripPreference> preferences,
                                       Function<TripPreference, String> preferenceValue) {
        List<AIConflictRequest.ConflictMember> members = preferences.stream()
                .map(preference -> AIConflictRequest.ConflictMember.builder()
                        .memberId(String.valueOf(preference.getUser().getId()))
                        .preference(preferenceValue.apply(preference))
                        .details(preference.getUser().getName())
                        .foodPreferences(splitPreferences(preference.getFoodPreferences()))
                        .shoppingPreferences(splitPreferences(preference.getShoppingPreferences()))
                        .needsAloneTime(preference.isNeedsAloneTime())
                        .build())
                .collect(Collectors.toList());
        long distinctValues = members.stream()
                .map(AIConflictRequest.ConflictMember::getPreference)
                .filter(value -> value != null && !value.equals("null to null") && !value.isBlank())
                .distinct()
                .count();
        if (distinctValues > 1) {
            conflicts.add(AIConflictRequest.Conflict.builder()
                    .conflictId(category)
                    .category(category)
                    .description(description)
                    .members(members)
                    .severity("medium")
                    .build());
        }
    }

    private List<String> splitPreferences(String preferences) {
        if (preferences == null || preferences.isBlank()) return List.of();
        return java.util.Arrays.stream(preferences.split("[,;\\n]"))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }

    private String summarizePreference(TripPreference preference) {
        List<String> parts = new ArrayList<>();
        if (preference.getBudgetMin() != null || preference.getBudgetMax() != null) {
            parts.add("budget " + preference.getBudgetMin() + " to " + preference.getBudgetMax());
        }
        List<String> destinations = preference.getPreferredDestinations().stream()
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
        String availability = summarizeAvailability(preference);
        if (!availability.isBlank()) parts.add("availability: " + availability);
        if (preference.getShoppingPreferences() != null) {
            parts.add("shopping: " + preference.getShoppingPreferences());
        }
        if (preference.isNeedsAloneTime()) parts.add("needs planned alone time");
        return parts.isEmpty() ? "No specific preferences provided" : String.join("; ", parts);
    }

    private String summarizeAvailability(TripPreference preference) {
        if (preference.getAvailableStartDate() != null || preference.getAvailableEndDate() != null) {
            return preference.getAvailableStartDate() + " to " + preference.getAvailableEndDate();
        }
        return preference.getDateRanges().stream()
                .map(range -> range.getStartDate() + " to " + range.getEndDate())
                .collect(Collectors.joining(", "));
    }

    private void persistAiConflicts(Trip trip, AIConflictResponse aiResponse) {
        if (aiResponse.getResolutions() == null) return;
        User currentUser = userService.getCurrentUser();
        Map<Conflict.ConflictType, Conflict> existing = new EnumMap<>(Conflict.ConflictType.class);
        conflictRepository.findByTripIdAndAiDetectedTrueAndStatus(
                        trip.getId(), Conflict.ConflictStatus.OPEN)
                .forEach(conflict -> existing.putIfAbsent(conflict.getType(), conflict));
        for (AIConflictResponse.ConflictResolution resolution : aiResponse.getResolutions()) {
            Conflict.ConflictType type = toConflictType(
                    resolution.getCategory() == null ? resolution.getConflictId() : resolution.getCategory());
            Conflict conflict = existing.computeIfAbsent(type, key -> Conflict.builder()
                    .trip(trip)
                    .createdBy(currentUser)
                    .type(key)
                    .aiDetected(true)
                    .build());
            conflict.setDescription(resolution.getAnalysis());
            conflict.setSuggestedSolution(resolution.getSuggestedFairSolution());
            conflictRepository.save(conflict);
        }
    }

    private Conflict.ConflictType toConflictType(String category) {
        String normalized = category == null ? "" : category.toLowerCase();
        if (normalized.contains("budget")) return Conflict.ConflictType.BUDGET;
        if (normalized.contains("date")) return Conflict.ConflictType.DATES;
        if (normalized.contains("activity")) return Conflict.ConflictType.ACTIVITY;
        return Conflict.ConflictType.LOCATION;
    }

    private ConflictResponse mapToConflictResponse(Long tripId, AIConflictResponse aiResponse) {
        if (aiResponse.getResolutions() == null) {
            return ConflictResponse.builder().tripId(tripId)
                    .conflicts(List.of()).suggestedCompromises(List.of()).build();
        }
        List<ConflictResponse.Conflict> conflicts = aiResponse.getResolutions().stream()
                .map(resolution -> ConflictResponse.Conflict.builder()
                        .type(resolution.getCategory())
                        .description(resolution.getAnalysis())
                        .involvedMembers((resolution.getAlternatives() == null ? List.<AIConflictResponse.AlternativeSolution>of()
                                : resolution.getAlternatives()).stream()
                                .flatMap(alternative -> alternative.getAffectedMembers().stream())
                                .distinct()
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());

        List<ConflictResponse.Compromise> compromises = aiResponse.getResolutions().stream()
                .flatMap(resolution -> (resolution.getAlternatives() == null
                        ? List.<AIConflictResponse.AlternativeSolution>of() : resolution.getAlternatives()).stream()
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
