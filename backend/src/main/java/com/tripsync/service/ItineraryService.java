package com.tripsync.service;

import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.ItineraryModifyRequest;
import com.tripsync.dto.response.AIItineraryModificationResponse;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.ItineraryResponse;
import com.tripsync.entity.*;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.exception.AIServiceException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.ItineraryRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.stream.Collectors;

/**
 * Itinerary Service — orchestrates AI itinerary generation and modification.
 *
 * VERSIONING LOGIC:
 * - Every generation creates a new version number.
 * - Modifications create new versions while archiving the old one.
 * - Users can compare versions to see what changed.
 */
@Service
public class ItineraryService {

    private static final Logger logger = LoggerFactory.getLogger(ItineraryService.class);

    private final ItineraryRepository itineraryRepository;
    private final DestinationRepository destinationRepository;
    private final TripPreferenceRepository preferenceRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;
    private final TripEventPublisher tripEventPublisher;

    public ItineraryService(ItineraryRepository itineraryRepository,
                            DestinationRepository destinationRepository,
                            TripPreferenceRepository preferenceRepository,
                            AIIntegrationService aiIntegrationService,
                            TripService tripService,
                            TripEventPublisher tripEventPublisher) {
        this.itineraryRepository = itineraryRepository;
        this.destinationRepository = destinationRepository;
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
        this.tripEventPublisher = tripEventPublisher;
    }

    /**
     * Generate a new itinerary using AI for the given trip.
     */
    @Transactional
    public ItineraryResponse generateItinerary(Long tripId) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        String destination = resolveDestination(tripId, trip);
        AIItineraryRequest aiRequest = buildItineraryRequest(
                trip, destination, trip.getStartDate(), trip.getEndDate(), trip.getBudget());

        AIItineraryResponse aiResponse = aiIntegrationService.generateItinerary(aiRequest);

        int nextVersion = itineraryRepository.countByTripId(tripId) + 1;
        Itinerary itinerary = buildItineraryFromAIResponse(
                trip, aiResponse.getDays(), aiResponse.getDestination(), aiResponse.getDurationDays(),
                aiResponse.getBudgetSummary().getTotalEstimatedCost(), nextVersion);
        Itinerary saved = itineraryRepository.save(itinerary);
        tripEventPublisher.publish(tripId, TripEventType.ITINERARY_UPDATED, saved.getId());

        logger.info("Generated itinerary v{} for trip {}", nextVersion, tripId);
        return mapToResponse(saved);
    }

    /**
     * Get all itinerary versions for a trip.
     */
    public List<ItineraryResponse> getItineraries(Long tripId) {
        tripService.validateMembership(tripId);
        tripService.findTripOrThrow(tripId);

        List<Itinerary> itineraries = itineraryRepository.findByTripIdOrderByVersionDesc(tripId);
        return itineraries.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    /**
     * Get a specific itinerary by ID.
     */
    public ItineraryResponse getItineraryById(Long tripId, Long itineraryId) {
        tripService.validateMembership(tripId);

        Itinerary itinerary = itineraryRepository.findById(itineraryId)
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary", "id", itineraryId));

        return mapToResponse(itinerary);
    }

    /**
     * Modify an existing itinerary — creates a new version.
     */
    @Transactional
    public ItineraryResponse modifyItinerary(Long tripId, Long itineraryId, ItineraryModifyRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        Itinerary existing = itineraryRepository.findById(itineraryId)
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary", "id", itineraryId));

        // Archive the old version
        existing.setStatus(Itinerary.ItineraryStatus.ARCHIVED);
        itineraryRepository.save(existing);

        LocalDate startDate = parseDate(request.getNewStartDate());
        if (startDate == null) startDate = trip.getStartDate();
        LocalDate endDate = parseDate(request.getNewEndDate());
        if (endDate == null) endDate = trip.getEndDate();
        if (startDate == null || endDate == null) {
            throw new AIServiceException("Trip dates are required to modify an itinerary");
        }
        int groupSize = trip.getGroupSize() == null ? 1 : trip.getGroupSize();
        String destination = request.getNewDestination() != null
                ? request.getNewDestination()
                : existing.getDestinationName();
        int durationDays = request.getNewTotalDays() == null
                ? (int) (ChronoUnit.DAYS.between(startDate, endDate) + 1)
                : request.getNewTotalDays();
        java.math.BigDecimal budget = request.getNewBudgetPerPerson() != null
                ? request.getNewBudgetPerPerson().multiply(java.math.BigDecimal.valueOf(groupSize))
                : trip.getBudget();

        AIItineraryModificationRequest aiRequest = AIItineraryModificationRequest.builder()
                .tripId(String.valueOf(tripId))
                .destination(destination)
                .country(resolveCountry(destination))
                .durationDays(durationDays)
                .startDate(startDate)
                .endDate(endDate)
                .numTravelers(groupSize)
                .currency("INR")
                .currentItinerary(toAiDays(existing))
                .lockedActivityIds(List.of())
                .modificationType(resolveModificationType(request))
                .modificationDetails(buildModificationDetails(request))
                .budgetMin(java.math.BigDecimal.ZERO)
                .budgetMax(budget == null ? java.math.BigDecimal.ZERO : budget)
                .preferences(buildModificationPreferences(request))
                .build();

        AIItineraryModificationResponse aiResponse = aiIntegrationService.modifyItinerary(aiRequest);

        int nextVersion = itineraryRepository.countByTripId(tripId) + 1;
        Itinerary modified = buildItineraryFromAIResponse(
                trip, aiResponse.getModifiedItinerary(), destination, durationDays,
                aiResponse.getBudgetSummary().getTotalEstimatedCost(), nextVersion);
        modified.setStatus(Itinerary.ItineraryStatus.MODIFIED);
        modified.setModificationNotes("Modified from v" + existing.getVersion() + ": " +
                (request.getModificationType() != null ? request.getModificationType() : "General modification"));

        Itinerary saved = itineraryRepository.save(modified);
        tripEventPublisher.publish(tripId, TripEventType.ITINERARY_UPDATED, saved.getId());
        logger.info("Modified itinerary: created v{} from v{} for trip {}", nextVersion, existing.getVersion(), tripId);

        return mapToResponse(saved);
    }

    /**
     * Compare two itinerary versions.
     */
    public Map<String, Object> compareVersions(Long tripId, Integer version1, Integer version2) {
        tripService.validateMembership(tripId);

        Itinerary it1 = itineraryRepository.findByTripIdAndVersion(tripId, version1)
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary", "version", version1));
        Itinerary it2 = itineraryRepository.findByTripIdAndVersion(tripId, version2)
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary", "version", version2));

        Map<String, Object> comparison = new HashMap<>();
        comparison.put("version1", mapToResponse(it1));
        comparison.put("version2", mapToResponse(it2));

        List<String> changes = new ArrayList<>();
        if (!Objects.equals(it1.getTotalDays(), it2.getTotalDays())) {
            changes.add("Total days changed from " + it1.getTotalDays() + " to " + it2.getTotalDays());
        }
        if (!Objects.equals(it1.getDestinationName(), it2.getDestinationName())) {
            changes.add("Destination changed from '" + it1.getDestinationName() + "' to '" + it2.getDestinationName() + "'");
        }
        if (it1.getTotalEstimatedCost() != null && it2.getTotalEstimatedCost() != null &&
                it1.getTotalEstimatedCost().compareTo(it2.getTotalEstimatedCost()) != 0) {
            changes.add("Total cost changed from " + it1.getTotalEstimatedCost() + " to " + it2.getTotalEstimatedCost());
        }
        if (it2.getModificationNotes() != null) {
            changes.add("Modification notes: " + it2.getModificationNotes());
        }
        comparison.put("changes", changes);

        return comparison;
    }

    // ==================== Helper Methods ====================

    private String resolveDestination(Long tripId, Trip trip) {
        List<Destination> selected = destinationRepository.findByTripIdAndIsSelected(tripId, true);
        if (!selected.isEmpty()) {
            return selected.get(0).getName();
        }
        return trip.getName();
    }

    private AIItineraryRequest buildItineraryRequest(
            Trip trip, String destination, LocalDate startDate, LocalDate endDate, java.math.BigDecimal budget) {
        if (startDate == null || endDate == null) {
            throw new AIServiceException("Trip dates are required to generate an itinerary");
        }
        int groupSize = trip.getGroupSize() == null ? 1 : trip.getGroupSize();
        List<TripPreference> preferences = preferenceRepository.findByTripId(trip.getId());
        List<String> interests = new ArrayList<>(trip.getInterests());
        preferences.stream()
                .flatMap(preference -> preference.getInterests().stream()
                        .map(PreferenceInterest::getInterest))
                .filter(interest -> !interests.contains(interest))
                .forEach(interests::add);
        List<String> activities = preferences.stream()
                .flatMap(preference -> preference.getActivities().stream())
                .distinct()
                .toList();
        List<String> foodPreferences = preferences.stream()
                .map(TripPreference::getFoodPreferences)
                .filter(value -> value != null && !value.isBlank())
                .flatMap(value -> java.util.Arrays.stream(value.split("[,;\\n]")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
        List<String> shoppingPreferences = preferences.stream()
                .map(TripPreference::getShoppingPreferences)
                .filter(value -> value != null && !value.isBlank())
                .flatMap(value -> java.util.Arrays.stream(value.split("[,;\\n]")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
        return AIItineraryRequest.builder()
                .tripId(String.valueOf(trip.getId()))
                .destination(destination)
                .country(resolveCountry(destination))
                .startDate(startDate)
                .endDate(endDate)
                .durationDays((int) (ChronoUnit.DAYS.between(startDate, endDate) + 1))
                .numTravelers(groupSize)
                .currency("INR")
                .minBudget(java.math.BigDecimal.ZERO)
                .maxBudget(budget == null ? java.math.BigDecimal.ZERO : budget)
                .interests(interests)
                .activities(activities)
                .foodPreferences(foodPreferences)
                .shoppingPreferences(shoppingPreferences)
                .needsAloneTime(preferences.stream().anyMatch(TripPreference::isNeedsAloneTime))
                .dietaryRestrictions(List.of())
                .accommodationPreference(null)
                .transportPreference(null)
                .constraints(List.of())
                .build();
    }

    private String resolveCountry(String destination) {
        if (destination == null || destination.isBlank()) return "Unknown";
        String[] parts = destination.split(",");
        return parts.length > 1 ? parts[parts.length - 1].trim() : "Unknown";
    }

    private String resolveModificationType(ItineraryModifyRequest request) {
        if (request.getModificationType() != null) {
            String normalized = request.getModificationType().trim().toLowerCase().replace(' ', '_');
            if (List.of("budget_change", "date_change", "add_activity", "remove_activity",
                    "change_accommodation", "change_transport", "replace_activity",
                    "destination_change", "duration_change").contains(normalized)) {
                return normalized;
            }
        }
        if (request.getNewDestination() != null) return "destination_change";
        if (request.getNewStartDate() != null || request.getNewEndDate() != null) return "date_change";
        if (request.getNewTotalDays() != null) return "duration_change";
        if (request.getNewBudgetPerPerson() != null) return "budget_change";
        if (request.getAddActivities() != null && !request.getAddActivities().isEmpty()) return "add_activity";
        if (request.getRemoveActivities() != null && !request.getRemoveActivities().isEmpty()) return "remove_activity";
        return "replace_activity";
    }

    private String buildModificationDetails(ItineraryModifyRequest request) {
        List<String> details = new ArrayList<>();
        if (request.getAdditionalNotes() != null && !request.getAdditionalNotes().isBlank()) {
            details.add(request.getAdditionalNotes());
        }
        if (request.getNewDestination() != null) details.add("Destination: " + request.getNewDestination());
        if (request.getNewStartDate() != null) details.add("Start date: " + request.getNewStartDate());
        if (request.getNewEndDate() != null) details.add("End date: " + request.getNewEndDate());
        if (request.getNewTotalDays() != null) details.add("Duration: " + request.getNewTotalDays() + " days");
        if (request.getNewBudgetPerPerson() != null) details.add("Budget per person: " + request.getNewBudgetPerPerson());
        if (request.getAddActivities() != null && !request.getAddActivities().isEmpty()) {
            details.add("Add activities: " + String.join(", ", request.getAddActivities()));
        }
        if (request.getRemoveActivities() != null && !request.getRemoveActivities().isEmpty()) {
            details.add("Remove activities: " + String.join(", ", request.getRemoveActivities()));
        }
        return details.isEmpty() ? "Revise the itinerary based on the requested modification." : String.join("; ", details);
    }

    private List<String> buildModificationPreferences(ItineraryModifyRequest request) {
        List<String> preferences = new ArrayList<>();
        if (request.getAdditionalNotes() != null && !request.getAdditionalNotes().isBlank()) {
            preferences.add(request.getAdditionalNotes());
        }
        if (request.getAddActivities() != null) preferences.addAll(request.getAddActivities());
        return preferences;
    }

    private List<AIItineraryResponse.DayPlan> toAiDays(Itinerary itinerary) {
        Map<Integer, List<ItineraryActivity>> activitiesByDay = itinerary.getActivities().stream()
                .collect(Collectors.groupingBy(ItineraryActivity::getDayNumber));
        return activitiesByDay.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<ItineraryActivity> activities = entry.getValue();
                    return AIItineraryResponse.DayPlan.builder()
                            .dayNumber(entry.getKey())
                            .date(activities.get(0).getActivityDate() == null
                                    ? null : activities.get(0).getActivityDate().toString())
                            .morning(toAiActivity(findActivity(activities, ItineraryActivity.TimeSlot.MORNING)))
                            .afternoon(toAiActivity(findActivity(activities, ItineraryActivity.TimeSlot.AFTERNOON)))
                            .evening(toAiActivity(findActivity(activities, ItineraryActivity.TimeSlot.EVENING)))
                            .dailyEstimatedCost(activities.stream()
                                    .map(ItineraryActivity::getEstimatedCost)
                                    .filter(Objects::nonNull)
                                    .mapToDouble(java.math.BigDecimal::doubleValue)
                                    .sum())
                            .notes(null)
                            .build();
                })
                .collect(Collectors.toList());
    }

    private ItineraryActivity findActivity(
            List<ItineraryActivity> activities, ItineraryActivity.TimeSlot timeSlot) {
        return activities.stream()
                .filter(activity -> activity.getTimeSlot() == timeSlot)
                .findFirst()
                .orElseThrow(() -> new AIServiceException(
                        "Existing itinerary is missing the " + timeSlot + " activity"));
    }

    private AIItineraryResponse.Activity toAiActivity(ItineraryActivity activity) {
        double duration = activity.getStartTime() != null && activity.getEndTime() != null
                ? Duration.between(activity.getStartTime(), activity.getEndTime()).toMinutes() / 60.0
                : 0.0;
        return AIItineraryResponse.Activity.builder()
                .activity(activity.getTitle())
                .location(activity.getLocation() == null ? "" : activity.getLocation())
                .description(activity.getDescription() == null ? "" : activity.getDescription())
                .estimatedDurationHours(duration)
                .estimatedCost(activity.getEstimatedCost() == null
                        ? 0.0 : activity.getEstimatedCost().doubleValue())
                .transportSuggestion(activity.getTransportSuggestion())
                .mealSuggestion(activity.getFoodSuggestion())
                .leisureSuggestion(activity.getNotes())
                .build();
    }

    private Itinerary buildItineraryFromAIResponse(
            Trip trip, List<AIItineraryResponse.DayPlan> days, String destination,
            Integer totalDays, Double totalCost, int version) {
        Itinerary itinerary = Itinerary.builder()
                .trip(trip)
                .version(version)
                .totalEstimatedCost(toAmount(totalCost))
                .totalDays(totalDays)
                .destinationName(destination)
                .activities(new ArrayList<>())
                .build();

        if (days != null) {
            for (AIItineraryResponse.DayPlan day : days) {
                for (ItineraryActivity.TimeSlot slot : ItineraryActivity.TimeSlot.values()) {
                    AIItineraryResponse.Activity aiActivity = switch (slot) {
                        case MORNING -> day.getMorning();
                        case AFTERNOON -> day.getAfternoon();
                        case EVENING -> day.getEvening();
                    };
                    itinerary.getActivities().add(ItineraryActivity.builder()
                            .itinerary(itinerary)
                            .dayNumber(day.getDayNumber())
                            .activityDate(parseDate(day.getDate()))
                            .timeSlot(slot)
                            .title(aiActivity.getActivity())
                            .description(aiActivity.getDescription())
                            .location(aiActivity.getLocation())
                            .estimatedCost(toAmount(aiActivity.getEstimatedCost()))
                            .foodSuggestion(aiActivity.getMealSuggestion())
                            .transportSuggestion(aiActivity.getTransportSuggestion())
                            .notes(aiActivity.getLeisureSuggestion() == null
                                    ? day.getNotes() : aiActivity.getLeisureSuggestion())
                            .build());
                }
            }
        }

        return itinerary;
    }

    private java.math.BigDecimal toAmount(Double value) {
        return value == null ? null : java.math.BigDecimal.valueOf(value);
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try { return LocalDate.parse(dateStr); }
        catch (DateTimeParseException e) { return null; }
    }

    private LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.isEmpty()) return null;
        try { return LocalTime.parse(timeStr); }
        catch (DateTimeParseException e) { return null; }
    }

    private ItineraryResponse mapToResponse(Itinerary itinerary) {
        Map<Integer, List<ItineraryActivity>> activitiesByDay = itinerary.getActivities().stream()
                .collect(Collectors.groupingBy(ItineraryActivity::getDayNumber));

        List<ItineraryResponse.DayPlanResponse> dayPlans = activitiesByDay.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<ItineraryResponse.ActivityResponse> actResponses = entry.getValue().stream()
                            .map(act -> ItineraryResponse.ActivityResponse.builder()
                                    .id(act.getId())
                                    .timeSlot(act.getTimeSlot().name())
                                    .title(act.getTitle())
                                    .description(act.getDescription())
                                    .location(act.getLocation())
                                    .estimatedCost(act.getEstimatedCost())
                                    .startTime(act.getStartTime() != null ? act.getStartTime().toString() : null)
                                    .endTime(act.getEndTime() != null ? act.getEndTime().toString() : null)
                                    .foodSuggestion(act.getFoodSuggestion())
                                    .transportSuggestion(act.getTransportSuggestion())
                                    .notes(act.getNotes())
                                    .build())
                            .collect(Collectors.toList());

                    return ItineraryResponse.DayPlanResponse.builder()
                            .dayNumber(entry.getKey())
                            .date(entry.getValue().get(0).getActivityDate() != null ?
                                    entry.getValue().get(0).getActivityDate().toString() : null)
                            .activities(actResponses)
                            .build();
                })
                .collect(Collectors.toList());

        return ItineraryResponse.builder()
                .id(itinerary.getId())
                .tripId(itinerary.getTrip().getId())
                .version(itinerary.getVersion())
                .status(itinerary.getStatus().name())
                .totalEstimatedCost(itinerary.getTotalEstimatedCost())
                .totalDays(itinerary.getTotalDays())
                .destinationName(itinerary.getDestinationName())
                .modificationNotes(itinerary.getModificationNotes())
                .generatedBy(itinerary.getGeneratedBy())
                .dayPlans(dayPlans)
                .createdAt(itinerary.getCreatedAt())
                .updatedAt(itinerary.getUpdatedAt())
                .build();
    }
}
