package com.tripsync.service;

import com.tripsync.dto.request.ItineraryProposalRequest;
import com.tripsync.dto.response.ItineraryProposalResponse;
import com.tripsync.entity.*;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.ItineraryChangeProposalRepository;
import com.tripsync.repository.ItineraryRepository;
import com.tripsync.repository.TripMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ItineraryProposalService {

    private final ItineraryChangeProposalRepository proposalRepository;
    private final ItineraryRepository itineraryRepository;
    private final TripMemberRepository tripMemberRepository;
    private final TripService tripService;
    private final UserService userService;
    private final TripEventPublisher tripEventPublisher;

    public ItineraryProposalService(ItineraryChangeProposalRepository proposalRepository,
                                    ItineraryRepository itineraryRepository,
                                    TripMemberRepository tripMemberRepository,
                                    TripService tripService,
                                    UserService userService,
                                    TripEventPublisher tripEventPublisher) {
        this.proposalRepository = proposalRepository;
        this.itineraryRepository = itineraryRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.tripEventPublisher = tripEventPublisher;
    }

    @Transactional(readOnly = true)
    public List<ItineraryProposalResponse> getProposals(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        List<Long> activeMemberIds = activeMemberIds(tripId);
        return proposalRepository.findByTripIdOrderByCreatedAtDesc(tripId).stream()
                .map(proposal -> mapToResponse(proposal, activeMemberIds))
                .toList();
    }

    @Transactional
    public ItineraryProposalResponse createProposal(Long tripId, ItineraryProposalRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        Itinerary itinerary = itineraryRepository
                .findFirstByTripIdAndStatusOrderByVersionDesc(tripId, Itinerary.ItineraryStatus.ACTIVE)
                .or(() -> itineraryRepository.findFirstByTripIdOrderByVersionDesc(tripId))
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary", "tripId", tripId));
        User proposer = userService.getCurrentUser();
        ItineraryChangeProposal proposal = ItineraryChangeProposal.builder()
                .trip(trip)
                .itinerary(itinerary)
                .proposedBy(proposer)
                .build();

        for (ItineraryProposalRequest.ChangeRequest changeRequest : request.getChanges()) {
            validateChange(itinerary, changeRequest);
            proposal.getChanges().add(toChange(proposal, changeRequest));
        }
        ItineraryChangeProposal saved = proposalRepository.save(proposal);
        tripEventPublisher.publish(tripId, TripEventType.ITINERARY_UPDATED, saved.getId());
        return mapToResponse(saved, activeMemberIds(tripId));
    }

    @Transactional
    public ItineraryProposalResponse approve(Long tripId, Long proposalId) {
        tripService.validateMembership(tripId);
        ItineraryChangeProposal proposal = findProposal(tripId, proposalId);
        if (proposal.getStatus() != ItineraryChangeProposal.ProposalStatus.PENDING) {
            throw new BadRequestException("Only pending proposals can be approved");
        }
        TripMember member = currentMember(tripId);
        if (!proposal.getApprovedMemberIds().contains(member.getId())) {
            proposal.getApprovedMemberIds().add(member.getId());
        }

        List<Long> activeMemberIds = activeMemberIds(tripId);
        Set<Long> approvedActiveMembers = proposal.getApprovedMemberIds().stream()
                .filter(activeMemberIds::contains)
                .collect(Collectors.toSet());
        if (!activeMemberIds.isEmpty() && approvedActiveMembers.containsAll(activeMemberIds)) {
            commitChanges(proposal);
            proposal.setStatus(ItineraryChangeProposal.ProposalStatus.APPROVED);
        }
        ItineraryChangeProposal saved = proposalRepository.save(proposal);
        tripEventPublisher.publish(tripId, TripEventType.ITINERARY_UPDATED, saved.getId());
        return mapToResponse(saved, activeMemberIds);
    }

    @Transactional
    public ItineraryProposalResponse reject(Long tripId, Long proposalId) {
        tripService.validateMembership(tripId);
        ItineraryChangeProposal proposal = findProposal(tripId, proposalId);
        if (proposal.getStatus() != ItineraryChangeProposal.ProposalStatus.PENDING) {
            throw new BadRequestException("Only pending proposals can be rejected");
        }
        TripMember member = currentMember(tripId);
        proposal.setRejectedByMemberId(member.getId());
        proposal.setStatus(ItineraryChangeProposal.ProposalStatus.REJECTED);
        ItineraryChangeProposal saved = proposalRepository.save(proposal);
        tripEventPublisher.publish(tripId, TripEventType.ITINERARY_UPDATED, saved.getId());
        return mapToResponse(saved, activeMemberIds(tripId));
    }

    private void validateChange(Itinerary itinerary, ItineraryProposalRequest.ChangeRequest change) {
        boolean targetsExistingActivity = change.getChangeType() != ItineraryProposalChange.ChangeType.ADD;
        if (targetsExistingActivity) {
            if (change.getActivityId() == null || itinerary.getActivities().stream()
                    .noneMatch(activity -> activity.getId().equals(change.getActivityId()))) {
                throw new BadRequestException("Remove and edit proposals must reference an activity in this itinerary");
            }
        }
        if (change.getChangeType() == ItineraryProposalChange.ChangeType.ADD
                || change.getChangeType() == ItineraryProposalChange.ChangeType.EDIT) {
            if (change.getChangeType() == ItineraryProposalChange.ChangeType.ADD
                    && (change.getDayNumber() == null || change.getDayNumber() < 1
                    || change.getDayNumber() > itinerary.getTotalDays())) {
                throw new BadRequestException("Added activity day must be within the itinerary");
            }
            if (change.getChangeType() == ItineraryProposalChange.ChangeType.ADD
                    && (change.getTimeSlot() == null || change.getTitle() == null
                    || change.getTitle().isBlank())) {
                throw new BadRequestException("Added activities require a time slot and title");
            }
            if (change.getEstimatedCost() != null && change.getEstimatedCost().signum() < 0) {
                throw new BadRequestException("Activity cost cannot be negative");
            }
        }
    }

    private ItineraryProposalChange toChange(ItineraryChangeProposal proposal,
                                              ItineraryProposalRequest.ChangeRequest request) {
        return ItineraryProposalChange.builder()
                .proposal(proposal)
                .changeType(request.getChangeType())
                .activityId(request.getActivityId())
                .dayNumber(request.getDayNumber())
                .activityDate(request.getActivityDate())
                .timeSlot(request.getTimeSlot())
                .title(request.getTitle())
                .description(request.getDescription())
                .location(request.getLocation())
                .estimatedCost(request.getEstimatedCost())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .foodSuggestion(request.getFoodSuggestion())
                .transportSuggestion(request.getTransportSuggestion())
                .notes(request.getNotes())
                .build();
    }

    private void commitChanges(ItineraryChangeProposal proposal) {
        Itinerary itinerary = proposal.getItinerary();
        for (ItineraryProposalChange change : proposal.getChanges()) {
            if (change.getChangeType() == ItineraryProposalChange.ChangeType.ADD) {
                itinerary.getActivities().add(ItineraryActivity.builder()
                        .itinerary(itinerary)
                        .dayNumber(change.getDayNumber())
                        .activityDate(change.getActivityDate())
                        .timeSlot(change.getTimeSlot())
                        .title(change.getTitle().trim())
                        .description(change.getDescription())
                        .location(change.getLocation())
                        .estimatedCost(change.getEstimatedCost() == null
                                ? BigDecimal.ZERO : change.getEstimatedCost())
                        .startTime(change.getStartTime())
                        .endTime(change.getEndTime())
                        .foodSuggestion(change.getFoodSuggestion())
                        .transportSuggestion(change.getTransportSuggestion())
                        .notes(change.getNotes())
                        .build());
            } else {
                ItineraryActivity activity = itinerary.getActivities().stream()
                        .filter(candidate -> candidate.getId().equals(change.getActivityId()))
                        .findFirst()
                        .orElseThrow(() -> new BadRequestException(
                                "The referenced activity no longer exists in this itinerary"));
                if (change.getChangeType() == ItineraryProposalChange.ChangeType.REMOVE) {
                    itinerary.getActivities().remove(activity);
                } else {
                    if (change.getDayNumber() != null) activity.setDayNumber(change.getDayNumber());
                    if (change.getActivityDate() != null) activity.setActivityDate(change.getActivityDate());
                    if (change.getTimeSlot() != null) activity.setTimeSlot(change.getTimeSlot());
                    if (change.getTitle() != null) activity.setTitle(change.getTitle().trim());
                    if (change.getDescription() != null) activity.setDescription(change.getDescription());
                    if (change.getLocation() != null) activity.setLocation(change.getLocation());
                    if (change.getEstimatedCost() != null) activity.setEstimatedCost(change.getEstimatedCost());
                    if (change.getStartTime() != null) activity.setStartTime(change.getStartTime());
                    if (change.getEndTime() != null) activity.setEndTime(change.getEndTime());
                    if (change.getFoodSuggestion() != null) activity.setFoodSuggestion(change.getFoodSuggestion());
                    if (change.getTransportSuggestion() != null) {
                        activity.setTransportSuggestion(change.getTransportSuggestion());
                    }
                    if (change.getNotes() != null) activity.setNotes(change.getNotes());
                }
            }
        }

        BigDecimal totalCost = itinerary.getActivities().stream()
                .map(ItineraryActivity::getEstimatedCost)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        itinerary.setTotalEstimatedCost(totalCost);
        itinerary.setStatus(Itinerary.ItineraryStatus.ACTIVE);
        itinerary.setModificationNotes("Updated after unanimous group approval of proposal #"
                + proposal.getId());
        itineraryRepository.findByTripIdOrderByVersionDesc(itinerary.getTrip().getId()).stream()
                .filter(other -> !other.getId().equals(itinerary.getId())
                        && other.getStatus() == Itinerary.ItineraryStatus.ACTIVE)
                .forEach(other -> other.setStatus(Itinerary.ItineraryStatus.ARCHIVED));
    }

    private ItineraryChangeProposal findProposal(Long tripId, Long proposalId) {
        ItineraryChangeProposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("ItineraryProposal", "id", proposalId));
        if (!Objects.equals(proposal.getTrip().getId(), tripId)) {
            throw new ResourceNotFoundException("ItineraryProposal", "id", proposalId);
        }
        return proposal;
    }

    private TripMember currentMember(Long tripId) {
        Long userId = userService.getCurrentUserId();
        return tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("TripMember", "userId", userId));
    }

    private List<Long> activeMemberIds(Long tripId) {
        return tripMemberRepository.findByTripId(tripId).stream()
                .map(TripMember::getId)
                .toList();
    }

    private ItineraryProposalResponse mapToResponse(ItineraryChangeProposal proposal,
                                                     List<Long> activeMemberIds) {
        List<Long> approvals = proposal.getApprovedMemberIds().stream()
                .filter(activeMemberIds::contains)
                .distinct()
                .toList();
        List<ItineraryProposalResponse.Change> changes = proposal.getChanges().stream()
                .map(change -> ItineraryProposalResponse.Change.builder()
                        .changeType(change.getChangeType())
                        .activityId(change.getActivityId())
                        .dayNumber(change.getDayNumber())
                        .activityDate(change.getActivityDate())
                        .timeSlot(change.getTimeSlot())
                        .title(change.getTitle())
                        .description(change.getDescription())
                        .location(change.getLocation())
                        .estimatedCost(change.getEstimatedCost())
                        .startTime(change.getStartTime())
                        .endTime(change.getEndTime())
                        .foodSuggestion(change.getFoodSuggestion())
                        .transportSuggestion(change.getTransportSuggestion())
                        .notes(change.getNotes())
                        .build())
                .toList();
        return ItineraryProposalResponse.builder()
                .id(proposal.getId())
                .itineraryId(proposal.getItinerary().getId())
                .itineraryVersion(proposal.getItinerary().getVersion())
                .proposedByUserId(proposal.getProposedBy().getId())
                .proposedByName(proposal.getProposedBy().getName())
                .status(proposal.getStatus())
                .approvedMemberIds(approvals)
                .approvalCount(approvals.size())
                .requiredApprovals(activeMemberIds.size())
                .changes(changes)
                .createdAt(proposal.getCreatedAt())
                .build();
    }
}
