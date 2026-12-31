package com.tripsync.service;

import com.tripsync.dto.request.CreateConflictRequest;
import com.tripsync.dto.response.ConflictRecordResponse;
import com.tripsync.entity.Conflict;
import com.tripsync.entity.Trip;
import com.tripsync.entity.User;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.repository.ConflictRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConflictService {

    private final ConflictRepository conflictRepository;
    private final TripService tripService;
    private final UserService userService;
    private final TripEventPublisher tripEventPublisher;

    public ConflictService(ConflictRepository conflictRepository, TripService tripService,
                           UserService userService, TripEventPublisher tripEventPublisher) {
        this.conflictRepository = conflictRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.tripEventPublisher = tripEventPublisher;
    }

    @Transactional(readOnly = true)
    public List<ConflictRecordResponse> getConflicts(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        return conflictRepository.findByTripIdOrderByCreatedAtDesc(tripId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConflictRecordResponse createConflict(Long tripId, CreateConflictRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        User currentUser = userService.getCurrentUser();
        Conflict conflict = Conflict.builder()
                .trip(trip)
                .createdBy(currentUser)
                .type(request.getType())
                .description(request.getDescription().trim())
                .build();
        Conflict savedConflict = conflictRepository.save(conflict);
        tripEventPublisher.publish(tripId, TripEventType.CONFLICT_UPDATED, savedConflict.getId());
        return mapToResponse(savedConflict);
    }

    public ConflictRecordResponse mapToResponse(Conflict conflict) {
        return ConflictRecordResponse.builder()
                .id(conflict.getId())
                .tripId(conflict.getTrip().getId())
                .type(conflict.getType())
                .description(conflict.getDescription())
                .status(conflict.getStatus())
                .aiDetected(conflict.isAiDetected())
                .suggestedSolution(conflict.getSuggestedSolution())
                .createdByName(conflict.getCreatedBy().getName())
                .createdAt(conflict.getCreatedAt())
                .build();
    }
}
