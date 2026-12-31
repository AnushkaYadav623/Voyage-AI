package com.tripsync.service;

import com.tripsync.dto.request.JoinTripRequest;
import com.tripsync.dto.response.TripMemberResponse;
import com.tripsync.dto.response.TripResponse;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripInvitation;
import com.tripsync.entity.TripMember;
import com.tripsync.entity.User;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.DuplicateResourceException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.TripInvitationRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Trip Member Service — handles membership, invitations, and join logic.
 */
@Service
public class TripMemberService {

    private static final Logger logger = LoggerFactory.getLogger(TripMemberService.class);

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final TripInvitationRepository tripInvitationRepository;
    private final TripService tripService;
    private final UserService userService;

    public TripMemberService(TripRepository tripRepository,
                             TripMemberRepository tripMemberRepository,
                             TripInvitationRepository tripInvitationRepository,
                             TripService tripService,
                             UserService userService) {
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.tripInvitationRepository = tripInvitationRepository;
        this.tripService = tripService;
        this.userService = userService;
    }

    /**
     * Generate an invitation for a trip. Only ADMIN can invite.
     * Returns the invitation code (the trip's invitation code is used for joining).
     */
    @Transactional
    public String generateInvitation(Long tripId) {
        Trip trip = tripService.findTripOrThrow(tripId);
        tripService.validateAdmin(tripId);
        User currentUser = userService.getCurrentUser();

        TripInvitation invitation = TripInvitation.builder()
                .trip(trip)
                .invitedBy(currentUser)
                .token(UUID.randomUUID().toString())
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
        tripInvitationRepository.save(invitation);

        logger.info("Invitation generated for trip '{}' by {}", trip.getName(), currentUser.getEmail());

        // Return the trip's invitation code for sharing
        return trip.getInvitationCode();
    }

    /**
     * Join a trip using an invitation code.
     */
    @Transactional
    public TripResponse joinTrip(JoinTripRequest request) {
        User currentUser = userService.getCurrentUser();

        Trip trip = tripRepository.findByInvitationCode(request.getInvitationCode())
                .orElseThrow(() -> new ResourceNotFoundException("Trip", "invitationCode", request.getInvitationCode()));

        // Check if already a member
        if (tripMemberRepository.existsByTripIdAndUserId(trip.getId(), currentUser.getId())) {
            throw new DuplicateResourceException("TripMember", "userId", currentUser.getId());
        }

        // Add as MEMBER
        TripMember member = TripMember.builder()
                .trip(trip)
                .user(currentUser)
                .role(TripMember.TripRole.MEMBER)
                .build();
        tripMemberRepository.save(member);

        logger.info("User {} joined trip '{}' (ID: {})", currentUser.getEmail(), trip.getName(), trip.getId());

        int memberCount = tripMemberRepository.findByTripId(trip.getId()).size();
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

    /**
     * List all members of a trip.
     */
    public List<TripMemberResponse> getMembers(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);

        List<TripMember> members = tripMemberRepository.findByTripId(tripId);
        return members.stream()
                .map(this::mapToMemberResponse)
                .collect(Collectors.toList());
    }

    /**
     * Remove a member from the trip. Only ADMIN can remove members.
     * Admin cannot remove themselves.
     */
    @Transactional
    public void removeMember(Long tripId, Long userId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateAdmin(tripId);

        Long currentUserId = userService.getCurrentUserId();
        if (currentUserId.equals(userId)) {
            throw new BadRequestException("Admin cannot remove themselves from the trip");
        }

        TripMember member = tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("TripMember", "userId", userId));

        tripMemberRepository.delete(member);
        logger.info("Member (userId: {}) removed from trip {}", userId, tripId);
    }

    private TripMemberResponse mapToMemberResponse(TripMember member) {
        return TripMemberResponse.builder()
                .id(member.getId())
                .userId(member.getUser().getId())
                .userName(member.getUser().getName())
                .userEmail(member.getUser().getEmail())
                .role(member.getRole().name())
                .joinedAt(member.getJoinedAt())
                .build();
    }
}
