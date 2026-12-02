package com.tripsync.service;

import com.tripsync.dto.request.AIConflictRequest;
import com.tripsync.dto.response.AIConflictResponse;
import com.tripsync.dto.response.ConflictResponse;
import com.tripsync.entity.ConflictAnalysis;
import com.tripsync.entity.PreferenceDestination;
import com.tripsync.entity.PreferenceInterest;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripPreference;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.ConflictAnalysisRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripPreferenceRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

    private final TripPreferenceRepository preferenceRepository;
    private final TripMemberRepository tripMemberRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;
    private final ConflictAnalysisRepository conflictAnalysisRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConflictResolutionService(TripPreferenceRepository preferenceRepository,
                                     TripMemberRepository tripMemberRepository,
                                     AIIntegrationService aiIntegrationService,
                                     TripService tripService,
                                     ConflictAnalysisRepository conflictAnalysisRepository) {
        this.preferenceRepository = preferenceRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
        this.conflictAnalysisRepository = conflictAnalysisRepository;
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
                    .generalRecommendations(List.of())
                    .build();
        }
        AIConflictResponse aiResponse = aiIntegrationService.analyzeConflicts(aiRequest);

        ConflictAnalysis savedAnalysis = conflictAnalysisRepository.save(ConflictAnalysis.builder()
                .trip(trip)
                .requestPayload(serialize(aiRequest))
                .responsePayload(serialize(aiResponse))
                .build());
        return mapToConflictResponse(tripId, savedAnalysis.getId(), aiRequest, aiResponse);
    }

    // ==================== Helper Methods ====================

    private AIConflictRequest buildConflictRequest(
            Long tripId, int groupSize, List<TripPreference> preferences) {
        List<AIConflictRequest.Conflict> conflicts = new ArrayList<>();

        List<TripPreference> budgetPreferences = preferences.stream()
                .filter(preference -> preference.getMinBudget() != null || preference.getMaxBudget() != null)
                .toList();
        BigDecimal highestMinimum = budgetPreferences.stream()
                .map(TripPreference::getMinBudget)
                .filter(value -> value != null)
                .max(BigDecimal::compareTo)
                .orElse(null);
        BigDecimal lowestMaximum = budgetPreferences.stream()
                .map(TripPreference::getMaxBudget)
                .filter(value -> value != null)
                .min(BigDecimal::compareTo)
                .orElse(null);
        if (highestMinimum != null && lowestMaximum != null && highestMinimum.compareTo(lowestMaximum) > 0) {
            List<AIConflictRequest.Member> members = budgetPreferences.stream()
                    .map(preference -> AIConflictRequest.Member.builder()
                            .memberId(String.valueOf(preference.getUser().getId()))
                            .preference("Budget range: " + formatBudget(preference.getMinBudget())
                                    + " to " + formatBudget(preference.getMaxBudget()) + " INR")
                            .details(preference.getUser().getName())
                            .build())
                    .collect(Collectors.toList());
            addConflict(conflicts, "budget-" + tripId, "budget",
                    "Member budget ranges do not overlap.", "high", members);
        }

        addDateConflict(conflicts, tripId, preferences);
        addTravelPaceConflict(conflicts, tripId, preferences);
        addDisjointValuesConflict(
                conflicts,
                tripId,
                "destination",
                "Members selected different destination preferences with no shared destination.",
                "Preferred destinations: ",
                "medium",
                preferences,
                preference -> preference.getDestinations().stream()
                        .map(PreferenceDestination::getDestinationName)
                        .filter(Objects::nonNull)
                        .toList());
        addDisjointValuesConflict(
                conflicts,
                tripId,
                "destination_style",
                "Members selected different travel interests with no shared style.",
                "Travel interests: ",
                "medium",
                preferences,
                preference -> preference.getInterests().stream()
                        .map(PreferenceInterest::getInterest)
                        .filter(Objects::nonNull)
                        .toList());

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

    private void addDateConflict(
            List<AIConflictRequest.Conflict> conflicts,
            Long tripId,
            List<TripPreference> preferences) {
        List<List<DateWindow>> memberDateWindows = preferences.stream()
                .map(preference -> preference.getDateRanges().stream()
                        .filter(range -> range.getStartDate() != null && range.getEndDate() != null)
                        .map(range -> new DateWindow(range.getStartDate(), range.getEndDate()))
                        .toList())
                .filter(windows -> !windows.isEmpty())
                .toList();
        if (memberDateWindows.size() < 2) {
            return;
        }

        List<DateWindow> commonWindows = new ArrayList<>(memberDateWindows.get(0));
        for (List<DateWindow> memberWindows : memberDateWindows.subList(1, memberDateWindows.size())) {
            List<DateWindow> intersections = new ArrayList<>();
            for (DateWindow common : commonWindows) {
                for (DateWindow memberWindow : memberWindows) {
                    LocalDate start = common.start().isAfter(memberWindow.start())
                            ? common.start() : memberWindow.start();
                    LocalDate end = common.end().isBefore(memberWindow.end())
                            ? common.end() : memberWindow.end();
                    if (!start.isAfter(end)) {
                        intersections.add(new DateWindow(start, end));
                    }
                }
            }
            commonWindows = intersections.stream().distinct().toList();
            if (commonWindows.isEmpty()) {
                break;
            }
        }
        if (!commonWindows.isEmpty()) {
            return;
        }

        List<AIConflictRequest.Member> members = new ArrayList<>();
        for (TripPreference preference : preferences) {
            List<DateWindow> windows = preference.getDateRanges().stream()
                    .filter(range -> range.getStartDate() != null && range.getEndDate() != null)
                    .map(range -> new DateWindow(range.getStartDate(), range.getEndDate()))
                    .toList();
            if (!windows.isEmpty()) {
                String dates = windows.stream()
                        .map(window -> window.start() + " to " + window.end())
                        .collect(Collectors.joining(" or "));
                members.add(member(preference, "Available dates: " + dates));
            }
        }
        addConflict(conflicts, "dates-" + tripId, "dates",
                "Member date ranges do not overlap.", "high", members);
    }

    private void addTravelPaceConflict(
            List<AIConflictRequest.Conflict> conflicts,
            Long tripId,
            List<TripPreference> preferences) {
        List<TripPreference> pacePreferences = preferences.stream()
                .filter(preference -> preference.getTravelPace() != null
                        && !preference.getTravelPace().isBlank())
                .toList();
        Set<String> paces = pacePreferences.stream()
                .map(preference -> preference.getTravelPace().trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (paces.size() > 1) {
            List<AIConflictRequest.Member> members = pacePreferences.stream()
                    .map(preference -> member(preference, "Preferred travel pace: " + preference.getTravelPace()))
                    .toList();
            addConflict(conflicts, "travel-pace-" + tripId, "travel_pace",
                    "Members prefer different travel paces.", "medium", members);
        }
    }

    private void addDisjointValuesConflict(
            List<AIConflictRequest.Conflict> conflicts,
            Long tripId,
            String category,
            String description,
            String preferenceLabel,
            String severity,
            List<TripPreference> preferences,
            Function<TripPreference, List<String>> valuesForPreference) {
        List<TripPreference> selectedPreferences = preferences.stream()
                .filter(preference -> !normalizedValues(valuesForPreference.apply(preference)).isEmpty())
                .toList();
        if (selectedPreferences.size() < 2) {
            return;
        }

        Set<String> commonValues = normalizedValues(valuesForPreference.apply(selectedPreferences.get(0)));
        selectedPreferences.stream()
                .skip(1)
                .map(valuesForPreference)
                .map(this::normalizedValues)
                .forEach(commonValues::retainAll);
        if (!commonValues.isEmpty()) {
            return;
        }

        List<AIConflictRequest.Member> members = selectedPreferences.stream()
                .map(preference -> member(
                        preference,
                        preferenceLabel + String.join(", ", valuesForPreference.apply(preference))))
                .toList();
        addConflict(conflicts, category + "-" + tripId, category, description, severity, members);
    }

    private Set<String> normalizedValues(List<String> values) {
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private AIConflictRequest.Member member(TripPreference preference, String preferenceDescription) {
        return AIConflictRequest.Member.builder()
                .memberId(String.valueOf(preference.getUser().getId()))
                .preference(preferenceDescription)
                .details(preference.getUser().getName())
                .build();
    }

    private void addConflict(
            List<AIConflictRequest.Conflict> conflicts,
            String conflictId,
            String category,
            String description,
            String severity,
            List<AIConflictRequest.Member> members) {
        if (members.size() >= 2) {
            conflicts.add(AIConflictRequest.Conflict.builder()
                    .conflictId(conflictId)
                    .category(category)
                    .description(description)
                    .members(members)
                    .severity(severity)
                    .build());
        }
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize conflict analysis for persistence", e);
        }
    }

    private record DateWindow(LocalDate start, LocalDate end) {
    }

    private String formatBudget(BigDecimal budget) {
        return budget == null ? "unspecified" : budget.toPlainString();
    }

    private ConflictResponse mapToConflictResponse(
            Long tripId,
            Long analysisId,
            AIConflictRequest request,
            AIConflictResponse aiResponse) {
        Map<String, String> severities = request.getConflicts().stream()
                .collect(Collectors.toMap(
                        AIConflictRequest.Conflict::getConflictId,
                        AIConflictRequest.Conflict::getSeverity));
        List<ConflictResponse.Conflict> conflicts = aiResponse.getResolutions().stream()
                .map(resolution -> ConflictResponse.Conflict.builder()
                        .type(resolution.getCategory())
                        .description(resolution.getAnalysis() + " Root cause: " + resolution.getUnderlyingReason())
                        .severity(severities.getOrDefault(resolution.getConflictId(), "medium").toUpperCase(Locale.ROOT))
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
                .analysisId(analysisId)
                .conflicts(conflicts)
                .suggestedCompromises(compromises)
                .generalRecommendations(aiResponse.getGeneralRecommendations())
                .disclaimer(aiResponse.getDisclaimer())
                .generatedAt(aiResponse.getGeneratedAt())
                .build();
    }
}
