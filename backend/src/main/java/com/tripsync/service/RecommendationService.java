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

        AIRecommendationRequest aiRequest = buildRecommendationRequest(tripId, preferences);
        AIRecommendationResponse aiResponse = aiIntegrationService.getRecommendations(aiRequest);

        List<Destination> destinations = aiResponse.getRecommendations().stream()
                .map(rec -> Destination.builder()
                        .trip(trip)
                        .name(rec.getName())
                        .country(rec.getCountry())
                        .description(rec.getDescription())
                        .estimatedCostPerPerson(rec.getEstimatedCostPerPerson())
                        .budgetCompatibility(rec.getBudgetCompatibility())
                        .interestCompatibility(rec.getInterestCompatibility())
                        .accommodationSuggestions(rec.getAccommodationSuggestions())
                        .attractionSuggestions(rec.getAttractionSuggestions())
                        .foodSuggestions(rec.getFoodSuggestions())
                        .transportationSuggestions(rec.getTransportationSuggestions())
                        .recommendationReason(rec.getRecommendationReason())
                        .aiConfidenceScore(rec.getAiConfidenceScore())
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

    private AIRecommendationRequest buildRecommendationRequest(Long tripId, List<TripPreference> preferences) {
        List<AIRecommendationRequest.MemberPreference> memberPrefs = preferences.stream()
                .map(pref -> AIRecommendationRequest.MemberPreference.builder()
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
                        .dateRanges(pref.getDateRanges().stream()
                                .map(dr -> AIRecommendationRequest.DateRange.builder()
                                        .startDate(dr.getStartDate().toString())
                                        .endDate(dr.getEndDate().toString())
                                        .build())
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());

        return AIRecommendationRequest.builder()
                .tripId(tripId)
                .memberPreferences(memberPrefs)
                .build();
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
