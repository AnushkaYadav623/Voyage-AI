package com.tripsync.service;

import com.tripsync.dto.request.PreferenceRequest;
import com.tripsync.dto.response.PreferenceResponse;
import com.tripsync.entity.*;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.DuplicateResourceException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Objects;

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
    private final TripEventPublisher tripEventPublisher;

    public PreferenceService(TripPreferenceRepository preferenceRepository,
                             TripService tripService,
                             UserService userService,
                             TripEventPublisher tripEventPublisher) {
        this.preferenceRepository = preferenceRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.tripEventPublisher = tripEventPublisher;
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

        TripPreference preference = TripPreference.builder()
                .trip(trip)
                .user(currentUser)
                .budgetMin(budgetMin(request))
                .budgetMax(budgetMax(request))
                .availableStartDate(availableStartDate(request))
                .availableEndDate(availableEndDate(request))
                .foodPreferences(request.getFoodPreferences())
                .shoppingPreferences(request.getShoppingPreferences())
                .needsAloneTime(request.isNeedsAloneTime())
                .accommodationPreferences(request.getAccommodationPreferences())
                .transportationPreferences(request.getTransportationPreferences())
                .dateRanges(new ArrayList<>())
                .preferredDestinations(new ArrayList<>())
                .interests(new ArrayList<>())
                .activities(new ArrayList<>())
                .build();

        addChildEntities(preference, request);
        TripPreference saved = preferenceRepository.save(preference);
        tripEventPublisher.publish(tripId, TripEventType.PREFERENCE_UPDATED, saved.getId());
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

        preference.setBudgetMin(budgetMin(request));
        preference.setBudgetMax(budgetMax(request));
        preference.setAvailableStartDate(availableStartDate(request));
        preference.setAvailableEndDate(availableEndDate(request));
        preference.setFoodPreferences(request.getFoodPreferences());
        preference.setShoppingPreferences(request.getShoppingPreferences());
        preference.setNeedsAloneTime(request.isNeedsAloneTime());
        preference.setAccommodationPreferences(request.getAccommodationPreferences());
        preference.setTransportationPreferences(request.getTransportationPreferences());

        // Clear old child entities and add new ones (orphanRemoval handles deletion)
        preference.getDateRanges().clear();
        preference.getPreferredDestinations().clear();
        preference.getInterests().clear();
        preference.getActivities().clear();

        addChildEntities(preference, request);
        TripPreference updated = preferenceRepository.save(preference);
        tripEventPublisher.publish(tripId, TripEventType.PREFERENCE_UPDATED, updated.getId());
        logger.info("Preferences updated for trip {} by user {}", tripId, currentUserId);

        return mapToResponse(updated);
    }

    /**
     * Get all group members' preferences for a trip.
     */
    @Transactional(readOnly = true)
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
    @Transactional(readOnly = true)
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
        BigDecimal minBudget = budgetMin(request);
        BigDecimal maxBudget = budgetMax(request);
        if (minBudget != null && maxBudget != null) {
            if (maxBudget.compareTo(minBudget) < 0) {
                throw new BadRequestException("Maximum budget must be greater than or equal to minimum budget");
            }
        }
        LocalDate startDate = availableStartDate(request);
        LocalDate endDate = availableEndDate(request);
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("Available end date must be on or after available start date");
        }
    }

    private BigDecimal budgetMin(PreferenceRequest request) {
        return request.getBudgetMin() != null ? request.getBudgetMin() : request.getMinBudget();
    }

    private BigDecimal budgetMax(PreferenceRequest request) {
        return request.getBudgetMax() != null ? request.getBudgetMax() : request.getMaxBudget();
    }

    private LocalDate availableStartDate(PreferenceRequest request) {
        if (request.getAvailableStartDate() != null) return request.getAvailableStartDate();
        return request.getDateRanges() == null ? null : request.getDateRanges().stream()
                .map(PreferenceRequest.DateRangeDto::getStartDate)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(null);
    }

    private LocalDate availableEndDate(PreferenceRequest request) {
        if (request.getAvailableEndDate() != null) return request.getAvailableEndDate();
        return request.getDateRanges() == null ? null : request.getDateRanges().stream()
                .map(PreferenceRequest.DateRangeDto::getEndDate)
                .filter(Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElse(null);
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
        List<String> destinations = request.getPreferredDestinations() != null
                ? request.getPreferredDestinations() : request.getDestinations();
        if (destinations != null) {
            for (String dest : destinations) {
                PreferenceDestination destination = PreferenceDestination.builder()
                        .preference(preference)
                        .destinationName(dest)
                        .build();
                preference.getPreferredDestinations().add(destination);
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
        if (request.getActivities() != null) {
            preference.getActivities().addAll(request.getActivities());
        }
    }

    private PreferenceResponse mapToResponse(TripPreference pref) {
        List<PreferenceResponse.DateRangeDto> dateRangeDtos = pref.getDateRanges().stream()
                .map(dr -> PreferenceResponse.DateRangeDto.builder()
                        .startDate(dr.getStartDate())
                        .endDate(dr.getEndDate())
                        .build())
                .collect(Collectors.toList());

        List<String> destinations = pref.getPreferredDestinations().stream()
                .map(PreferenceDestination::getDestinationName)
                .collect(Collectors.toList());
        LocalDate availableStartDate = pref.getAvailableStartDate() != null
                ? pref.getAvailableStartDate()
                : pref.getDateRanges().stream()
                        .map(PreferenceDateRange::getStartDate)
                        .filter(Objects::nonNull)
                        .min(LocalDate::compareTo)
                        .orElse(null);
        LocalDate availableEndDate = pref.getAvailableEndDate() != null
                ? pref.getAvailableEndDate()
                : pref.getDateRanges().stream()
                        .map(PreferenceDateRange::getEndDate)
                        .filter(Objects::nonNull)
                        .max(LocalDate::compareTo)
                        .orElse(null);

        List<String> interests = pref.getInterests().stream()
                .map(PreferenceInterest::getInterest)
                .collect(Collectors.toList());

        return PreferenceResponse.builder()
                .id(pref.getId())
                .userId(pref.getUser().getId())
                .userName(pref.getUser().getName())
                .budgetMin(pref.getBudgetMin())
                .budgetMax(pref.getBudgetMax())
                .availableStartDate(availableStartDate)
                .availableEndDate(availableEndDate)
                .preferredDestinations(destinations)
                .activities(new ArrayList<>(pref.getActivities()))
                .shoppingPreferences(pref.getShoppingPreferences())
                .needsAloneTime(pref.isNeedsAloneTime())
                .minBudget(pref.getBudgetMin())
                .maxBudget(pref.getBudgetMax())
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
