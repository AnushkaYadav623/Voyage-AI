package com.tripsync.service;

import com.tripsync.dto.request.CreateTripRequest;
import com.tripsync.dto.request.UpdateTripRequest;
import com.tripsync.dto.response.TripResponse;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripMember;
import com.tripsync.entity.User;
import com.tripsync.exception.AccessDeniedException;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Trip Service — handles trip CRUD and business logic.
 */
@Service
public class TripService {

    private static final Logger logger = LoggerFactory.getLogger(TripService.class);

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserService userService;

    public TripService(TripRepository tripRepository,
                       TripMemberRepository tripMemberRepository,
                       UserService userService) {
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.userService = userService;
    }

    /**
     * Create a new trip. The creator automatically becomes ADMIN.
     */
    @Transactional
    public TripResponse createTrip(CreateTripRequest request) {
        User currentUser = userService.getCurrentUser();

        // Validate dates if both provided
        if (request.getStartDate() != null && request.getEndDate() != null) {
            if (request.getEndDate().isBefore(request.getStartDate())) {
                throw new BadRequestException("End date must be after start date");
            }
        }

        // Generate unique invitation code
        String invitationCode = generateUniqueInvitationCode();

        Trip trip = Trip.builder()
                .name(request.getName())
                .description(request.getDescription())
                .destination(request.getDestination())
                .budget(request.getBudget())
                .groupSize(request.getGroupSize())
                .interests(new ArrayList<>(request.getInterests()))
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .invitationCode(invitationCode)
                .createdBy(currentUser)
                .build();

        Trip savedTrip = tripRepository.save(trip);

        // Add creator as ADMIN member
        TripMember adminMember = TripMember.builder()
                .trip(savedTrip)
                .user(currentUser)
                .role(TripMember.TripRole.ADMIN)
                .build();
        tripMemberRepository.save(adminMember);

        logger.info("Trip created: '{}' (ID: {}) by user {}", savedTrip.getName(), savedTrip.getId(), currentUser.getEmail());

        return mapToTripResponse(savedTrip, 1);
    }

    /**
     * Get all trips the current user is a member of.
     */
    public List<TripResponse> getMyTrips() {
        Long currentUserId = userService.getCurrentUserId();
        List<TripMember> memberships = tripMemberRepository.findByUserId(currentUserId);

        return memberships.stream()
                .map(membership -> {
                    Trip trip = membership.getTrip();
                    int memberCount = tripMemberRepository.findByTripId(trip.getId()).size();
                    return mapToTripResponse(trip, memberCount);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get trip details by ID. Only accessible to trip members.
     */
    public TripResponse getTripById(Long tripId) {
        Trip trip = findTripOrThrow(tripId);
        validateMembership(tripId);
        int memberCount = tripMemberRepository.findByTripId(tripId).size();
        return mapToTripResponse(trip, memberCount);
    }

    /**
     * Update a trip. Only the trip ADMIN can update.
     */
    @Transactional
    public TripResponse updateTrip(Long tripId, UpdateTripRequest request) {
        Trip trip = findTripOrThrow(tripId);
        validateAdmin(tripId);

        if (StringUtils.hasText(request.getName())) {
            trip.setName(request.getName());
        }
        if (request.getDescription() != null) {
            trip.setDescription(request.getDescription());
        }
        if (request.getDestination() != null) {
            trip.setDestination(request.getDestination());
        }
        if (request.getBudget() != null) {
            trip.setBudget(request.getBudget());
        }
        if (request.getGroupSize() != null) {
            trip.setGroupSize(request.getGroupSize());
        }
        if (request.getInterests() != null) {
            trip.setInterests(new ArrayList<>(request.getInterests()));
        }
        if (request.getStartDate() != null) {
            trip.setStartDate(request.getStartDate());
        }
        if (request.getEndDate() != null) {
            trip.setEndDate(request.getEndDate());
        }
        if (StringUtils.hasText(request.getStatus())) {
            try {
                trip.setStatus(Trip.TripStatus.valueOf(request.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid trip status: " + request.getStatus());
            }
        }

        // Re-validate dates
        if (trip.getStartDate() != null && trip.getEndDate() != null) {
            if (trip.getEndDate().isBefore(trip.getStartDate())) {
                throw new BadRequestException("End date must be after start date");
            }
        }

        Trip updatedTrip = tripRepository.save(trip);
        int memberCount = tripMemberRepository.findByTripId(tripId).size();
        return mapToTripResponse(updatedTrip, memberCount);
    }

    /**
     * Delete/cancel a trip. Only the trip ADMIN can delete.
     */
    @Transactional
    public void deleteTrip(Long tripId) {
        findTripOrThrow(tripId);
        validateAdmin(tripId);
        tripRepository.deleteById(tripId);
        logger.info("Trip deleted: ID {}", tripId);
    }

    // ==================== Helper Methods ====================

    public Trip findTripOrThrow(Long tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip", "id", tripId));
    }

    /**
     * Verify the current user is a member of the trip.
     */
    public void validateMembership(Long tripId) {
        Long userId = userService.getCurrentUserId();
        if (!tripMemberRepository.existsByTripIdAndUserId(tripId, userId)) {
            throw new AccessDeniedException("You are not a member of this trip");
        }
    }

    /**
     * Verify the current user is the ADMIN of the trip.
     */
    public void validateAdmin(Long tripId) {
        Long userId = userService.getCurrentUserId();
        TripMember member = tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this trip"));
        if (member.getRole() != TripMember.TripRole.ADMIN) {
            throw new AccessDeniedException("Only the trip admin can perform this action");
        }
    }

    private String generateUniqueInvitationCode() {
        String code;
        do {
            code = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (tripRepository.existsByInvitationCode(code));
        return code;
    }

    private TripResponse mapToTripResponse(Trip trip, int memberCount) {
        return TripResponse.builder()
                .id(trip.getId())
                .name(trip.getName())
                .description(trip.getDescription())
                .destination(trip.getDestination())
                .budget(trip.getBudget())
                .groupSize(trip.getGroupSize())
                .interests(trip.getInterests())
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .status(trip.getStatus().name())
                .invitationCode(trip.getInvitationCode())
                .createdById(trip.getCreatedBy().getId())
                .createdByName(trip.getCreatedBy().getName())
                .memberCount(memberCount)
                .createdAt(trip.getCreatedAt())
                .build();
    }
}
