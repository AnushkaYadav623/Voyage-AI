package com.tripsync.service;

import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.dto.response.DestinationResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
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
    private final TripPreferenceRepository preferenceRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;
    private final UserService userService;

    public RecommendationService(DestinationRepository destinationRepository,
                                  TripPreferenceRepository preferenceRepository,
                                  AIIntegrationService aiIntegrationService,
                                  TripService tripService,
                                  UserService userService) {
        this.destinationRepository = destinationRepository;
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
        this.userService = userService;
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
                        .estimatedCostPerPerson(toAmount(rec.getEstimatedPerPersonCost()))
                        .budgetCompatibility(rec.getBudgetCompatibility())
                        .interestCompatibility(rec.getSuitabilityLabel())
                        .attractionSuggestions(join(rec.getMainAttractions()))
                        .recommendationReason(join(rec.getReasons()))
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
        Set<String> interests = new LinkedHashSet<>(trip.getInterests());
        preferences.forEach(preference -> preference.getInterests().stream()
                .map(PreferenceInterest::getInterest)
                .forEach(interests::add));
        List<String> accommodationPreferences = preferences.stream()
                .map(TripPreference::getAccommodationPreferences)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.toList());
        List<String> transportPreferences = preferences.stream()
                .map(TripPreference::getTransportationPreferences)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.toList());
        List<String> activities = preferences.stream()
                .flatMap(preference -> preference.getActivities().stream())
                .distinct()
                .collect(Collectors.toList());
        List<String> foodPreferences = preferences.stream()
                .map(TripPreference::getFoodPreferences)
                .filter(value -> value != null && !value.isBlank())
                .flatMap(value -> java.util.Arrays.stream(value.split("[,;\\n]")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        List<String> shoppingPreferences = preferences.stream()
                .map(TripPreference::getShoppingPreferences)
                .filter(value -> value != null && !value.isBlank())
                .flatMap(value -> java.util.Arrays.stream(value.split("[,;\\n]")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .collect(Collectors.toList());
        int durationDays = trip.getStartDate() != null && trip.getEndDate() != null
                ? (int) (java.time.temporal.ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1)
                : 0;
        java.math.BigDecimal maximumBudget = trip.getBudget() != null
                ? trip.getBudget()
                : preferences.stream()
                        .map(TripPreference::getBudgetMax)
                        .filter(java.util.Objects::nonNull)
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        return AIRecommendationRequest.builder()
                .tripId(String.valueOf(trip.getId()))
                .groupSize(trip.getGroupSize() == null ? 1 : trip.getGroupSize())
                .currency("INR")
                .departureLocation("Unspecified")
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .durationDays(durationDays > 0 ? durationDays : null)
                .minBudget(java.math.BigDecimal.ZERO)
                .maxBudget(maximumBudget)
                .interests(new ArrayList<>(interests))
                .preferredEnvironments(List.of())
                .activities(activities)
                .foodPreferences(foodPreferences)
                .shoppingPreferences(shoppingPreferences)
                .needsAloneTime(preferences.stream().anyMatch(TripPreference::isNeedsAloneTime))
                .accommodationPreference(String.join(", ", accommodationPreferences))
                .transportPreference(String.join(", ", transportPreferences))
                .constraints(List.of())
                .build();
    }

    private java.math.BigDecimal toAmount(Double value) {
        return value == null ? null : java.math.BigDecimal.valueOf(value);
    }

    private String join(List<String> values) {
        return values == null || values.isEmpty() ? null : String.join(", ", values);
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
