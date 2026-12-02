package com.tripsync.service;

import com.tripsync.dto.request.AIRecommendationMemberPreference;
import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.dto.response.DestinationResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Recommendation Service — orchestrates AI destination recommendations.
 *
 * FLOW:
 * 1. Collect all group member preferences for the trip.
 * 2. Build an AIRecommendationRequest DTO.
 * 3. Send to AIIntegrationService (which calls FastAPI or returns mock).
 * 4. Validate and store the AI response as Destination entities.
 * 5. Return DestinationResponse DTOs to the controller.
 */
@Service
public class RecommendationService {

    private static final Logger logger = LoggerFactory.getLogger(RecommendationService.class);

    private final DestinationRepository destinationRepository;
    private final TripMemberRepository tripMemberRepository;
    private final TripPreferenceRepository preferenceRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;

    public RecommendationService(DestinationRepository destinationRepository,
                                  TripMemberRepository tripMemberRepository,
                                  TripPreferenceRepository preferenceRepository,
                                  AIIntegrationService aiIntegrationService,
                                  TripService tripService) {
        this.destinationRepository = destinationRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
    }

    /**
     * Generate AI-powered destination recommendations for a trip.
     */
    @Transactional
    public List<DestinationResponse> generateRecommendations(Long tripId) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        List<TripPreference> preferences = preferenceRepository.findByTripId(tripId);
        if (preferences.isEmpty()) {
            throw new ResourceNotFoundException("Preferences", "tripId", tripId);
        }

        AIRecommendationRequest aiRequest = buildRecommendationRequest(trip, preferences);
        AIRecommendationResponse aiResponse = aiIntegrationService.getRecommendations(aiRequest);

        List<Destination> destinations = aiResponse.getRecommendations().stream()
                .map(rec -> Destination.builder()
                        .trip(trip)
                        .name(rec.getName())
                        .country(rec.getCountry())
                        .description(rec.getDescription())
                        .estimatedCostPerPerson(rec.getEstimatedPerPersonCost())
                        .budgetCompatibility(rec.getBudgetCompatibility())
                        .interestCompatibility(rec.getSuitabilityLabel())
                        .attractionSuggestions(String.join(", ", rec.getMainAttractions()))
                        .foodSuggestions(null)
                        .recommendationReason(buildRecommendationReason(rec))
                        .aiConfidenceScore(rec.getSuitabilityScore())
                        .build())
                .collect(Collectors.toList());

        List<Destination> saved = destinationRepository.saveAll(destinations);
        logger.info("Stored {} AI recommendations for trip {}", saved.size(), tripId);

        return saved.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * Get all stored recommendations for a trip.
     */
    public List<DestinationResponse> getRecommendations(Long tripId) {
        tripService.validateMembership(tripId);
        tripService.findTripOrThrow(tripId);

        List<Destination> destinations = destinationRepository.findByTripId(tripId);
        return destinations.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * Select a destination for the trip (admin only).
     */
    @Transactional
    public DestinationResponse selectDestination(Long tripId, Long destinationId) {
        tripService.validateAdmin(tripId);

        Destination destination = destinationRepository.findById(destinationId)
                .orElseThrow(() -> new ResourceNotFoundException("Destination", "id", destinationId));

        // Deselect all other destinations for this trip
        List<Destination> allDestinations = destinationRepository.findByTripId(tripId);
        allDestinations.forEach(d -> d.setIsSelected(false));
        destinationRepository.saveAll(allDestinations);

        // Select the chosen destination
        destination.setIsSelected(true);
        Destination saved = destinationRepository.save(destination);

        logger.info("Destination '{}' selected for trip {}", saved.getName(), tripId);
        return mapToResponse(saved);
    }

    // ==================== Helper Methods ====================

    private AIRecommendationRequest buildRecommendationRequest(Trip trip, List<TripPreference> preferences) {
        Long tripId = trip.getId();
        BigDecimal minBudget = sumBudgets(preferences, true);
        BigDecimal maxBudget = sumBudgets(preferences, false);
        return AIRecommendationRequest.builder()
                .tripId(String.valueOf(tripId))
                .groupSize(Math.max(1, tripMemberRepository.findByTripId(tripId).size()))
                .currency("INR")
                .departureLocation("Not specified")
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .durationDays(trip.getStartDate() != null && trip.getEndDate() != null
                        ? Math.toIntExact(java.time.temporal.ChronoUnit.DAYS.between(
                                trip.getStartDate(), trip.getEndDate()) + 1)
                        : null)
                .minBudget(minBudget)
                .maxBudget(maxBudget.max(minBudget))
                .interests(preferences.stream()
                        .flatMap(pref -> pref.getInterests().stream())
                        .map(PreferenceInterest::getInterest)
                        .distinct()
                        .collect(Collectors.toList()))
                .preferredEnvironments(List.of())
                .memberPreferences(preferences.stream()
                        .map(this::mapMemberPreference)
                        .collect(Collectors.toList()))
                .activities(List.of())
                .accommodationPreference(preferences.stream()
                        .map(TripPreference::getAccommodationPreferences)
                        .filter(value -> value != null && !value.isBlank())
                        .distinct()
                        .collect(Collectors.joining(", ")))
                .transportPreference(preferences.stream()
                        .map(TripPreference::getTransportationPreferences)
                        .filter(value -> value != null && !value.isBlank())
                        .distinct()
                        .collect(Collectors.joining(", ")))
                .constraints(List.of())
                .build();
    }

    private AIRecommendationMemberPreference mapMemberPreference(TripPreference preference) {
        return AIRecommendationMemberPreference.builder()
                .memberName(preference.getUser().getName())
                .preferredDestinations(preference.getDestinations().stream()
                        .map(PreferenceDestination::getDestinationName)
                        .collect(Collectors.toList()))
                .travelStyle(preference.getTravelPace())
                .interests(preference.getInterests().stream()
                        .map(PreferenceInterest::getInterest)
                        .collect(Collectors.toList()))
                .minBudget(preference.getMinBudget())
                .maxBudget(preference.getMaxBudget())
                .dateConstraints(preference.getDateRanges().stream()
                        .map(dateRange -> dateRange.getStartDate() + " to " + dateRange.getEndDate())
                        .collect(Collectors.toList()))
                .foodPreferences(preference.getFoodPreferences())
                .accommodationPreference(preference.getAccommodationPreferences())
                .transportPreference(preference.getTransportationPreferences())
                .build();
    }

    private String buildRecommendationReason(AIRecommendationResponse.DestinationRecommendation recommendation) {
        List<String> details = new java.util.ArrayList<>();
        if (recommendation.getReasons() != null) {
            details.addAll(recommendation.getReasons());
        }
        if (recommendation.getPreferenceMatchDetails() != null
                && !recommendation.getPreferenceMatchDetails().isEmpty()) {
            details.add("Preference matches: " + String.join("; ", recommendation.getPreferenceMatchDetails()));
        }
        return String.join(". ", details);
    }

    private BigDecimal sumBudgets(List<TripPreference> preferences, boolean minimum) {
        return preferences.stream()
                .map(preference -> minimum ? preference.getMinBudget() : preference.getMaxBudget())
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private DestinationResponse mapToResponse(Destination dest) {
        return DestinationResponse.builder()
                .id(dest.getId())
                .tripId(dest.getTrip().getId())
                .name(dest.getName())
                .country(dest.getCountry())
                .description(dest.getDescription())
                .estimatedCostPerPerson(dest.getEstimatedCostPerPerson())
                .budgetCompatibility(dest.getBudgetCompatibility())
                .interestCompatibility(dest.getInterestCompatibility())
                .accommodationSuggestions(dest.getAccommodationSuggestions())
                .attractionSuggestions(dest.getAttractionSuggestions())
                .foodSuggestions(dest.getFoodSuggestions())
                .transportationSuggestions(dest.getTransportationSuggestions())
                .recommendationReason(dest.getRecommendationReason())
                .aiConfidenceScore(dest.getAiConfidenceScore())
                .isSelected(dest.getIsSelected())
                .createdAt(dest.getCreatedAt())
                .build();
    }
}
