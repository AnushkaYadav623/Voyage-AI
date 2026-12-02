package com.tripsync.service;

import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.AIItineraryModificationRequest;
import com.tripsync.dto.request.ItineraryModifyRequest;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.AIItineraryModificationResponse;
import com.tripsync.dto.response.ItineraryResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.ItineraryRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    private final TripMemberRepository tripMemberRepository;
    private final TripPreferenceRepository preferenceRepository;
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;

    public ItineraryService(ItineraryRepository itineraryRepository,
                            DestinationRepository destinationRepository,
                            TripMemberRepository tripMemberRepository,
                            TripPreferenceRepository preferenceRepository,
                            AIIntegrationService aiIntegrationService,
                            TripService tripService) {
        this.itineraryRepository = itineraryRepository;
        this.destinationRepository = destinationRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.preferenceRepository = preferenceRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
    }

    /**
     * Generate a new itinerary using AI for the given trip.
     */
    @Transactional
    public ItineraryResponse generateItinerary(Long tripId) {
        return generateItinerary(tripId, null);
    }

    @Transactional
    public ItineraryResponse generateItinerary(Long tripId, String requestedDestination) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        ResolvedDestination resolvedDestination = resolveDestination(tripId, trip, requestedDestination);
        String destination = resolvedDestination.name();
        int totalDays = calculateTotalDays(trip);
        if (trip.getStartDate() == null || trip.getEndDate() == null) {
            throw new BadRequestException("Trip start and end dates are required to generate an itinerary");
        }

        AIItineraryRequest aiRequest = buildItineraryRequest(
                trip, destination, resolvedDestination.country(),
                trip.getStartDate(), trip.getEndDate(), totalDays);

        AIItineraryResponse aiResponse = aiIntegrationService.generateItinerary(aiRequest);

        int nextVersion = itineraryRepository.countByTripId(tripId) + 1;
        Itinerary itinerary = buildItineraryFromAIResponse(trip, aiResponse, nextVersion);
        Itinerary saved = itineraryRepository.save(itinerary);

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

        int groupSize = Math.max(1, tripMemberRepository.findByTripId(tripId).size());
        int durationDays = request.getNewTotalDays() != null
                ? request.getNewTotalDays()
                : existing.getTotalDays() != null ? existing.getTotalDays() : calculateTotalDays(trip);
        LocalDate startDate = request.getNewStartDate() != null && !request.getNewStartDate().isBlank()
                ? parseRequestedDate(request.getNewStartDate(), "newStartDate")
                : existing.getActivities().stream()
                        .map(ItineraryActivity::getActivityDate)
                        .filter(Objects::nonNull)
                        .min(LocalDate::compareTo)
                        .orElse(trip.getStartDate());
        if (startDate == null) {
            throw new BadRequestException("A start date is required to modify an itinerary");
        }
        LocalDate endDate = request.getNewEndDate() != null && !request.getNewEndDate().isBlank()
                ? parseRequestedDate(request.getNewEndDate(), "newEndDate")
                : startDate.plusDays(durationDays - 1L);
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("The itinerary start date must not be after its end date");
        }

        String destination = request.getNewDestination() != null && !request.getNewDestination().isBlank()
                ? request.getNewDestination()
                : existing.getDestinationName();
        AIItineraryModificationRequest aiRequest = AIItineraryModificationRequest.builder()
                .tripId(String.valueOf(tripId))
                .destination(destination)
                .country(resolveCountry(tripId, destination))
                .durationDays(durationDays)
                .startDate(startDate)
                .endDate(endDate)
                .numTravelers(groupSize)
                .currency("INR")
                .currentItinerary(toAIItineraryDays(existing, destination, durationDays, startDate))
                .lockedActivityIds(request.getLockedActivityIds() == null
                        ? List.of() : request.getLockedActivityIds())
                .modificationType(resolveModificationType(request))
                .modificationDetails(buildModificationDetails(request))
                .budgetMin(request.getNewBudgetPerPerson() == null
                        ? null : request.getNewBudgetPerPerson().multiply(BigDecimal.valueOf(groupSize)))
                .budgetMax(request.getNewBudgetPerPerson() == null
                        ? null : request.getNewBudgetPerPerson().multiply(BigDecimal.valueOf(groupSize)))
                .preferences(buildModificationPreferences(tripId))
                .build();

        AIItineraryModificationResponse aiResponse = aiIntegrationService.modifyItinerary(aiRequest);

        // Archive the old version only after AI has returned successfully.
        existing.setStatus(Itinerary.ItineraryStatus.ARCHIVED);
        itineraryRepository.save(existing);

        int nextVersion = itineraryRepository.countByTripId(tripId) + 1;
        Itinerary modified = buildItineraryFromModificationResponse(
                trip, destination, durationDays, aiResponse, nextVersion);
        modified.setStatus(Itinerary.ItineraryStatus.MODIFIED);
        modified.setModificationNotes("Modified from v" + existing.getVersion() + ": " +
                (request.getModificationType() != null ? request.getModificationType() : "General modification"));

        Itinerary saved = itineraryRepository.save(modified);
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

    private ResolvedDestination resolveDestination(Long tripId, Trip trip, String requestedDestination) {
        if (requestedDestination != null && !requestedDestination.isBlank()) {
            return parseDestination(requestedDestination);
        }
        List<Destination> selected = destinationRepository.findByTripIdAndIsSelected(tripId, true);
        if (!selected.isEmpty()) {
            Destination destination = selected.get(0);
            return new ResolvedDestination(
                    destination.getName(),
                    destination.getCountry() == null || destination.getCountry().isBlank()
                            ? "Not specified" : destination.getCountry());
        }
        String tripDestination = extractTripDestination(trip.getDescription());
        if (tripDestination != null) {
            return parseDestination(tripDestination);
        }
        throw new BadRequestException(
                "Choose a recommended destination or enter a destination before generating an itinerary");
    }

    private ResolvedDestination parseDestination(String destination) {
        String cleaned = destination.trim();
        int separator = cleaned.lastIndexOf(',');
        if (separator > 0 && separator < cleaned.length() - 1) {
            return new ResolvedDestination(
                    cleaned.substring(0, separator).trim(),
                    cleaned.substring(separator + 1).trim());
        }
        return new ResolvedDestination(cleaned, "Not specified");
    }

    private String resolveCountry(Long tripId, String destinationName) {
        return destinationRepository.findByTripIdAndIsSelected(tripId, true).stream()
                .filter(destination -> destination.getName().equalsIgnoreCase(destinationName))
                .map(Destination::getCountry)
                .filter(country -> country != null && !country.isBlank())
                .findFirst()
                .orElseGet(() -> parseDestination(destinationName).country());
    }

    private String extractTripDestination(String description) {
        if (description == null) {
            return null;
        }
        return description.lines()
                .map(String::trim)
                .filter(line -> line.regionMatches(true, 0, "Destination:", 0, "Destination:".length()))
                .map(line -> line.substring("Destination:".length()).trim())
                .filter(destination -> !destination.isBlank())
                .findFirst()
                .orElse(null);
    }

    private int calculateTotalDays(Trip trip) {
        if (trip.getStartDate() != null && trip.getEndDate() != null) {
            long days = ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1;
            return Math.max(1, (int) days);
        }
        return 3;
    }

    private AIItineraryRequest buildItineraryRequest(
            Trip trip, String destination, String country,
            LocalDate startDate, LocalDate endDate, int durationDays) {
        List<TripPreference> preferences = preferenceRepository.findByTripId(trip.getId());
        int groupSize = Math.max(1, tripMemberRepository.findByTripId(trip.getId()).size());
        BigDecimal minBudget = sumBudgets(preferences, true);
        BigDecimal maxBudget = sumBudgets(preferences, false).max(minBudget);

        return AIItineraryRequest.builder()
                .tripId(String.valueOf(trip.getId()))
                .destination(destination)
                .country(country)
                .startDate(startDate)
                .endDate(endDate)
                .durationDays(durationDays)
                .numTravelers(groupSize)
                .currency("INR")
                .minBudget(minBudget)
                .maxBudget(maxBudget)
                .interests(preferences.stream()
                        .flatMap(preference -> preference.getInterests().stream())
                        .map(PreferenceInterest::getInterest)
                        .distinct()
                        .collect(Collectors.toList()))
                .activities(List.of())
                .foodPreferences(preferences.stream()
                        .map(TripPreference::getFoodPreferences)
                        .filter(value -> value != null && !value.isBlank())
                        .flatMap(value -> java.util.Arrays.stream(value.split("[,;]")))
                        .map(String::trim)
                        .filter(value -> !value.isEmpty())
                        .distinct()
                        .collect(Collectors.toList()))
                .dietaryRestrictions(List.of())
                .accommodationPreference(joinPreferences(preferences, true))
                .transportPreference(joinPreferences(preferences, false))
                .constraints(List.of())
                .build();
    }

    private BigDecimal sumBudgets(List<TripPreference> preferences, boolean minimum) {
        return preferences.stream()
                .map(preference -> minimum ? preference.getMinBudget() : preference.getMaxBudget())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record ResolvedDestination(String name, String country) {
    }

    private String joinPreferences(List<TripPreference> preferences, boolean accommodation) {
        return preferences.stream()
                .map(preference -> accommodation
                        ? preference.getAccommodationPreferences()
                        : preference.getTransportationPreferences())
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private String resolveModificationType(ItineraryModifyRequest request) {
        String provided = request.getModificationType();
        if (provided != null && !provided.isBlank()) {
            String normalized = provided.trim().toLowerCase().replace(' ', '_').replace('-', '_');
            return switch (normalized) {
                case "budget", "budget_adjustment" -> "budget_change";
                case "date", "dates" -> "date_change";
                case "duration" -> "duration_change";
                case "destination" -> "destination_change";
                case "accommodation" -> "change_accommodation";
                case "transport" -> "change_transport";
                case "activity" -> request.getAddActivities() != null && !request.getAddActivities().isEmpty()
                        ? "add_activity" : "replace_activity";
                case "budget_change", "date_change", "add_activity", "remove_activity",
                        "change_accommodation", "change_transport", "replace_activity",
                        "destination_change", "duration_change" -> normalized;
                default -> throw new BadRequestException("Unsupported itinerary modification type: " + provided);
            };
        }
        if (request.getNewBudgetPerPerson() != null) return "budget_change";
        if (request.getNewStartDate() != null || request.getNewEndDate() != null) return "date_change";
        if (request.getNewTotalDays() != null) return "duration_change";
        if (request.getNewDestination() != null) return "destination_change";
        if (request.getAddActivities() != null && !request.getAddActivities().isEmpty()) return "add_activity";
        if (request.getRemoveActivities() != null && !request.getRemoveActivities().isEmpty()) return "remove_activity";
        return "replace_activity";
    }

    private String buildModificationDetails(ItineraryModifyRequest request) {
        List<String> details = new ArrayList<>();
        if (request.getNewBudgetPerPerson() != null) {
            details.add("Set the budget to " + request.getNewBudgetPerPerson() + " per person.");
        }
        if (request.getNewStartDate() != null) details.add("New start date: " + request.getNewStartDate() + ".");
        if (request.getNewEndDate() != null) details.add("New end date: " + request.getNewEndDate() + ".");
        if (request.getNewTotalDays() != null) details.add("New duration: " + request.getNewTotalDays() + " days.");
        if (request.getNewDestination() != null) details.add("New destination: " + request.getNewDestination() + ".");
        if (request.getAddActivities() != null && !request.getAddActivities().isEmpty()) {
            details.add("Add activities: " + String.join(", ", request.getAddActivities()) + ".");
        }
        if (request.getRemoveActivities() != null && !request.getRemoveActivities().isEmpty()) {
            details.add("Remove activities: " + String.join(", ", request.getRemoveActivities()) + ".");
        }
        if (request.getAdditionalNotes() != null && !request.getAdditionalNotes().isBlank()) {
            details.add(request.getAdditionalNotes().trim());
        }
        if (details.isEmpty()) {
            throw new BadRequestException("At least one itinerary modification detail is required");
        }
        return String.join(" ", details);
    }

    private List<String> buildModificationPreferences(Long tripId) {
        return preferenceRepository.findByTripId(tripId).stream()
                .flatMap(preference -> java.util.stream.Stream.concat(
                        preference.getInterests().stream().map(PreferenceInterest::getInterest),
                        java.util.stream.Stream.of(
                                preference.getFoodPreferences(),
                                preference.getAccommodationPreferences(),
                                preference.getTransportationPreferences())))
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.toList());
    }

    private List<AIItineraryResponse.ItineraryDay> toAIItineraryDays(
            Itinerary itinerary, String destination, int durationDays, LocalDate startDate) {
        Map<Integer, List<ItineraryActivity>> activitiesByDay = itinerary.getActivities() == null
                ? Collections.emptyMap()
                : itinerary.getActivities().stream().collect(Collectors.groupingBy(ItineraryActivity::getDayNumber));
        List<AIItineraryResponse.ItineraryDay> days = new ArrayList<>();
        for (int dayNumber = 1; dayNumber <= durationDays; dayNumber++) {
            List<ItineraryActivity> dayActivities = activitiesByDay.getOrDefault(dayNumber, List.of());
            LocalDate dayDate = dayActivities.stream()
                    .map(ItineraryActivity::getActivityDate)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(startDate.plusDays(dayNumber - 1L));
            BigDecimal dailyCost = dayActivities.stream()
                    .map(ItineraryActivity::getEstimatedCost)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            days.add(AIItineraryResponse.ItineraryDay.builder()
                    .dayNumber(dayNumber)
                    .date(dayDate.toString())
                    .morning(toAITimeSlot(dayActivities, ItineraryActivity.TimeSlot.MORNING, destination))
                    .afternoon(toAITimeSlot(dayActivities, ItineraryActivity.TimeSlot.AFTERNOON, destination))
                    .evening(toAITimeSlot(dayActivities, ItineraryActivity.TimeSlot.EVENING, destination))
                    .dailyEstimatedCost(dailyCost)
                    .notes("Existing itinerary")
                    .build());
        }
        return days;
    }

    private AIItineraryResponse.TimeSlotActivity toAITimeSlot(
            List<ItineraryActivity> activities, ItineraryActivity.TimeSlot slot, String destination) {
        List<ItineraryActivity> slotActivities = activities.stream()
                .filter(activity -> activity.getTimeSlot() == slot)
                .toList();
        if (slotActivities.isEmpty()) {
            return AIItineraryResponse.TimeSlotActivity.builder()
                    .activity("No scheduled activity")
                    .location(destination)
                    .description("This time slot is currently unscheduled.")
                    .estimatedDurationHours(0.0)
                    .estimatedCost(BigDecimal.ZERO)
                    .build();
        }
        return AIItineraryResponse.TimeSlotActivity.builder()
                .activity(slotActivities.stream().map(ItineraryActivity::getTitle)
                        .filter(Objects::nonNull).collect(Collectors.joining("; ")))
                .location(slotActivities.stream().map(ItineraryActivity::getLocation)
                        .filter(Objects::nonNull).distinct().collect(Collectors.joining("; ")))
                .description(slotActivities.stream().map(ItineraryActivity::getDescription)
                        .filter(Objects::nonNull).collect(Collectors.joining("; ")))
                .estimatedDurationHours(0.0)
                .estimatedCost(slotActivities.stream().map(ItineraryActivity::getEstimatedCost)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add))
                .transportSuggestion(slotActivities.stream().map(ItineraryActivity::getTransportSuggestion)
                        .filter(Objects::nonNull).distinct().collect(Collectors.joining("; ")))
                .mealSuggestion(slotActivities.stream().map(ItineraryActivity::getFoodSuggestion)
                        .filter(Objects::nonNull).distinct().collect(Collectors.joining("; ")))
                .build();
    }

    private Itinerary buildItineraryFromAIResponse(Trip trip, AIItineraryResponse aiResponse, int version) {
        return buildItinerary(trip, aiResponse.getDestination(), aiResponse.getDurationDays(),
                aiResponse.getBudgetSummary().getTotalEstimatedCost(), aiResponse.getDays(), version);
    }

    private Itinerary buildItineraryFromModificationResponse(
            Trip trip, String destination, int durationDays, AIItineraryModificationResponse aiResponse, int version) {
        return buildItinerary(trip, destination, durationDays, aiResponse.getBudgetSummary().getTotalEstimatedCost(),
                aiResponse.getModifiedItinerary(), version);
    }

    private Itinerary buildItinerary(
            Trip trip,
            String destination,
            Integer durationDays,
            BigDecimal totalEstimatedCost,
            List<AIItineraryResponse.ItineraryDay> days,
            int version) {
        Itinerary itinerary = Itinerary.builder()
                .trip(trip)
                .version(version)
                .totalEstimatedCost(totalEstimatedCost)
                .totalDays(durationDays)
                .destinationName(destination)
                .activities(new ArrayList<>())
                .build();

        for (AIItineraryResponse.ItineraryDay day : days) {
            addActivity(itinerary, day, day.getMorning(), ItineraryActivity.TimeSlot.MORNING);
            addActivity(itinerary, day, day.getAfternoon(), ItineraryActivity.TimeSlot.AFTERNOON);
            addActivity(itinerary, day, day.getEvening(), ItineraryActivity.TimeSlot.EVENING);
        }
        return itinerary;
    }

    private void addActivity(
            Itinerary itinerary,
            AIItineraryResponse.ItineraryDay day,
            AIItineraryResponse.TimeSlotActivity slot,
            ItineraryActivity.TimeSlot timeSlot) {
        String notes = java.util.stream.Stream.of(day.getNotes(), slot.getLeisureSuggestion())
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining(" "));
        itinerary.getActivities().add(ItineraryActivity.builder()
                .itinerary(itinerary)
                .dayNumber(day.getDayNumber())
                .activityDate(parseDate(day.getDate()))
                .timeSlot(timeSlot)
                .title(slot.getActivity())
                .description(slot.getDescription())
                .location(slot.getLocation())
                .estimatedCost(slot.getEstimatedCost())
                .foodSuggestion(slot.getMealSuggestion())
                .transportSuggestion(slot.getTransportSuggestion())
                .notes(notes.isBlank() ? null : notes)
                .build());
    }

    private LocalDate parseRequestedDate(String date, String field) {
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new BadRequestException(field + " must be an ISO date (YYYY-MM-DD)");
        }
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            return LocalDate.parse(dateStr);
        } catch (DateTimeParseException e) {
            return null;
        }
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
