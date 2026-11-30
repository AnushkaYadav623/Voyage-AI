package com.tripsync.service;

import com.tripsync.dto.request.AIItineraryRequest;
import com.tripsync.dto.request.ItineraryModifyRequest;
import com.tripsync.dto.response.AIItineraryResponse;
import com.tripsync.dto.response.ItineraryResponse;
import com.tripsync.entity.*;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.ItineraryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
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
    private final AIIntegrationService aiIntegrationService;
    private final TripService tripService;

    public ItineraryService(ItineraryRepository itineraryRepository,
                            DestinationRepository destinationRepository,
                            AIIntegrationService aiIntegrationService,
                            TripService tripService) {
        this.itineraryRepository = itineraryRepository;
        this.destinationRepository = destinationRepository;
        this.aiIntegrationService = aiIntegrationService;
        this.tripService = tripService;
    }

    /**
     * Generate a new itinerary using AI for the given trip.
     */
    @Transactional
    public ItineraryResponse generateItinerary(Long tripId) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);

        String destination = resolveDestination(tripId, trip);
        int totalDays = calculateTotalDays(trip);

        AIItineraryRequest aiRequest = AIItineraryRequest.builder()
                .tripId(tripId)
                .destination(destination)
                .startDate(trip.getStartDate() != null ? trip.getStartDate().toString() : null)
                .endDate(trip.getEndDate() != null ? trip.getEndDate().toString() : null)
                .totalDays(totalDays)
                .build();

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

        // Archive the old version
        existing.setStatus(Itinerary.ItineraryStatus.ARCHIVED);
        itineraryRepository.save(existing);

        AIItineraryRequest baseRequest = AIItineraryRequest.builder()
                .tripId(tripId)
                .destination(request.getNewDestination() != null ? request.getNewDestination() : existing.getDestinationName())
                .startDate(request.getNewStartDate() != null ? request.getNewStartDate() :
                        (trip.getStartDate() != null ? trip.getStartDate().toString() : null))
                .endDate(request.getNewEndDate() != null ? request.getNewEndDate() :
                        (trip.getEndDate() != null ? trip.getEndDate().toString() : null))
                .totalDays(request.getNewTotalDays() != null ? request.getNewTotalDays() : existing.getTotalDays())
                .budgetPerPerson(request.getNewBudgetPerPerson())
                .build();

        AIItineraryResponse aiResponse = aiIntegrationService.modifyItinerary(baseRequest, request);

        int nextVersion = itineraryRepository.countByTripId(tripId) + 1;
        Itinerary modified = buildItineraryFromAIResponse(trip, aiResponse, nextVersion);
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

    private String resolveDestination(Long tripId, Trip trip) {
        List<Destination> selected = destinationRepository.findByTripIdAndIsSelected(tripId, true);
        if (!selected.isEmpty()) {
            return selected.get(0).getName();
        }
        return trip.getName();
    }

    private int calculateTotalDays(Trip trip) {
        if (trip.getStartDate() != null && trip.getEndDate() != null) {
            long days = ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1;
            return Math.max(1, (int) days);
        }
        return 3;
    }

    private Itinerary buildItineraryFromAIResponse(Trip trip, AIItineraryResponse aiResponse, int version) {
        Itinerary itinerary = Itinerary.builder()
                .trip(trip)
                .version(version)
                .totalEstimatedCost(aiResponse.getTotalEstimatedCost())
                .totalDays(aiResponse.getTotalDays())
                .destinationName(aiResponse.getDestination())
                .activities(new ArrayList<>())
                .build();

        if (aiResponse.getDayPlans() != null) {
            for (AIItineraryResponse.DayPlan dayPlan : aiResponse.getDayPlans()) {
                if (dayPlan.getActivities() != null) {
                    for (AIItineraryResponse.Activity act : dayPlan.getActivities()) {
                        ItineraryActivity activity = ItineraryActivity.builder()
                                .itinerary(itinerary)
                                .dayNumber(dayPlan.getDayNumber())
                                .activityDate(parseDate(dayPlan.getDate()))
                                .timeSlot(parseTimeSlot(act.getTimeSlot()))
                                .title(act.getTitle())
                                .description(act.getDescription())
                                .location(act.getLocation())
                                .estimatedCost(act.getEstimatedCost())
                                .startTime(parseTime(act.getStartTime()))
                                .endTime(parseTime(act.getEndTime()))
                                .foodSuggestion(act.getFoodSuggestion())
                                .transportSuggestion(act.getTransportSuggestion())
                                .notes(act.getNotes())
                                .build();
                        itinerary.getActivities().add(activity);
                    }
                }
            }
        }

        return itinerary;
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

    private ItineraryActivity.TimeSlot parseTimeSlot(String slot) {
        if (slot == null) return ItineraryActivity.TimeSlot.MORNING;
        try { return ItineraryActivity.TimeSlot.valueOf(slot.toUpperCase()); }
        catch (IllegalArgumentException e) { return ItineraryActivity.TimeSlot.MORNING; }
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
