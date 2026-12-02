package com.tripsync.service;

import com.tripsync.dto.request.PreferenceRequest;
import com.tripsync.dto.response.PreferenceResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.DuplicateResourceException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Preference Service — handles travel preference submission, update, and retrieval.
 *
 * BUSINESS RULES:
 * - Each member can submit ONE preference per trip.
 * - Submitting again after first submission should use the UPDATE endpoint.
 * - All group members can view everyone's preferences.
 * - Only the preference owner can update their own preferences.
 */
@Service
public class PreferenceService {

    private static final Logger logger = LoggerFactory.getLogger(PreferenceService.class);

    private final TripPreferenceRepository preferenceRepository;
    private final TripService tripService;
    private final UserService userService;

    public PreferenceService(TripPreferenceRepository preferenceRepository,
                             TripService tripService,
                             UserService userService) {
        this.preferenceRepository = preferenceRepository;
        this.tripService = tripService;
        this.userService = userService;
    }

    /**
     * Submit preferences for a trip (first time).
     */
    @Transactional
    public PreferenceResponse submitPreferences(Long tripId, PreferenceRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        User currentUser = userService.getCurrentUser();

        // Check for duplicate
        if (preferenceRepository.existsByTripIdAndUserId(tripId, currentUser.getId())) {
            throw new DuplicateResourceException("Preference", "tripId+userId",
                    tripId + "+" + currentUser.getId());
        }

        validateBudget(request);
        String travelPace = normalizeTravelPace(request.getTravelPace());

        TripPreference preference = TripPreference.builder()
                .trip(trip)
                .user(currentUser)
                .minBudget(request.getMinBudget())
                .maxBudget(request.getMaxBudget())
                .travelPace(travelPace)
                .foodPreferences(request.getFoodPreferences())
                .accommodationPreferences(request.getAccommodationPreferences())
                .transportationPreferences(request.getTransportationPreferences())
                .dateRanges(new ArrayList<>())
                .destinations(new ArrayList<>())
                .interests(new ArrayList<>())
                .build();

        addChildEntities(preference, request);
        TripPreference saved = preferenceRepository.save(preference);
        logger.info("Preferences submitted for trip {} by user {}", tripId, currentUser.getEmail());

        return mapToResponse(saved);
    }

    /**
     * Update existing preferences for a trip.
     */
    @Transactional
    public PreferenceResponse updatePreferences(Long tripId, PreferenceRequest request) {
        tripService.validateMembership(tripId);
        Long currentUserId = userService.getCurrentUserId();

        TripPreference preference = preferenceRepository.findByTripIdAndUserId(tripId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference", "tripId", tripId));

        validateBudget(request);
        String travelPace = normalizeTravelPace(request.getTravelPace());

        preference.setMinBudget(request.getMinBudget());
        preference.setMaxBudget(request.getMaxBudget());
        preference.setTravelPace(travelPace);
        preference.setFoodPreferences(request.getFoodPreferences());
        preference.setAccommodationPreferences(request.getAccommodationPreferences());
        preference.setTransportationPreferences(request.getTransportationPreferences());

        // Clear old child entities and add new ones (orphanRemoval handles deletion)
        preference.getDateRanges().clear();
        preference.getDestinations().clear();
        preference.getInterests().clear();

        addChildEntities(preference, request);
        TripPreference updated = preferenceRepository.save(preference);
        logger.info("Preferences updated for trip {} by user {}", tripId, currentUserId);

        return mapToResponse(updated);
    }

    /**
     * Get all group members' preferences for a trip.
     */
    public List<PreferenceResponse> getGroupPreferences(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);

        List<TripPreference> preferences = preferenceRepository.findByTripId(tripId);
        return preferences.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get the current user's preferences for a trip.
     */
    public PreferenceResponse getMyPreferences(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Long currentUserId = userService.getCurrentUserId();

        TripPreference preference = preferenceRepository.findByTripIdAndUserId(tripId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference", "tripId", tripId));

        return mapToResponse(preference);
    }

    // ==================== Helper Methods ====================

    private void validateBudget(PreferenceRequest request) {
        if (request.getMinBudget() != null && request.getMaxBudget() != null) {
            if (request.getMaxBudget().compareTo(request.getMinBudget()) < 0) {
                throw new BadRequestException("Maximum budget must be greater than or equal to minimum budget");
            }
        }
        if (request.getDateRanges() != null) {
            for (PreferenceRequest.DateRangeDto dateRange : request.getDateRanges()) {
                if (dateRange == null
                        || dateRange.getStartDate() == null
                        || dateRange.getEndDate() == null
                        || dateRange.getEndDate().isBefore(dateRange.getStartDate())) {
                    throw new BadRequestException("Each date range must have a valid start and end date");
                }
            }
        }
    }

    private String normalizeTravelPace(String travelPace) {
        if (travelPace == null || travelPace.isBlank()) {
            return null;
        }

        String normalized = travelPace.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("RELAXED", "BALANCED", "PACKED").contains(normalized)) {
            throw new BadRequestException("Travel pace must be RELAXED, BALANCED, or PACKED");
        }
        return normalized;
    }

    private void addChildEntities(TripPreference preference, PreferenceRequest request) {
        // Add date ranges
        if (request.getDateRanges() != null) {
            for (PreferenceRequest.DateRangeDto dr : request.getDateRanges()) {
                PreferenceDateRange dateRange = PreferenceDateRange.builder()
                        .preference(preference)
                        .startDate(dr.getStartDate())
                        .endDate(dr.getEndDate())
                        .build();
                preference.getDateRanges().add(dateRange);
            }
        }

        // Add destinations
        if (request.getDestinations() != null) {
            for (String dest : request.getDestinations()) {
                PreferenceDestination destination = PreferenceDestination.builder()
                        .preference(preference)
                        .destinationName(dest)
                        .build();
                preference.getDestinations().add(destination);
            }
        }

        // Add interests
        if (request.getInterests() != null) {
            for (String interest : request.getInterests()) {
                PreferenceInterest preferenceInterest = PreferenceInterest.builder()
                        .preference(preference)
                        .interest(interest)
                        .build();
                preference.getInterests().add(preferenceInterest);
            }
        }
    }

    private PreferenceResponse mapToResponse(TripPreference pref) {
        List<PreferenceResponse.DateRangeDto> dateRangeDtos = pref.getDateRanges().stream()
                .map(dr -> PreferenceResponse.DateRangeDto.builder()
                        .startDate(dr.getStartDate())
                        .endDate(dr.getEndDate())
                        .build())
                .collect(Collectors.toList());

        List<String> destinations = pref.getDestinations().stream()
                .map(PreferenceDestination::getDestinationName)
                .collect(Collectors.toList());

        List<String> interests = pref.getInterests().stream()
                .map(PreferenceInterest::getInterest)
                .collect(Collectors.toList());

        return PreferenceResponse.builder()
                .id(pref.getId())
                .userId(pref.getUser().getId())
                .userName(pref.getUser().getName())
                .minBudget(pref.getMinBudget())
                .maxBudget(pref.getMaxBudget())
                .travelPace(pref.getTravelPace())
                .dateRanges(dateRangeDtos)
                .destinations(destinations)
                .interests(interests)
                .foodPreferences(pref.getFoodPreferences())
                .accommodationPreferences(pref.getAccommodationPreferences())
                .transportationPreferences(pref.getTransportationPreferences())
                .createdAt(pref.getCreatedAt())
                .updatedAt(pref.getUpdatedAt())
                .build();
    }
}
