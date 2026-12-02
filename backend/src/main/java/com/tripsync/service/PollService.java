package com.tripsync.service;

import com.tripsync.dto.request.CreatePollRequest;
import com.tripsync.dto.response.PollResponse;
import com.tripsync.entity.Notification;
import com.tripsync.entity.Poll;
import com.tripsync.entity.PollOption;
import com.tripsync.entity.Trip;
import com.tripsync.entity.User;
import com.tripsync.entity.Vote;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.PollRepository;
import com.tripsync.repository.UserRepository;
import com.tripsync.repository.VoteRepository;
import com.tripsync.repository.PollOptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PollService {
    private final PollRepository pollRepository;
    private final VoteRepository voteRepository;
    private final PollOptionRepository pollOptionRepository;
    private final UserRepository userRepository;
    private final TripService tripService;
    private final UserService userService;
    private final NotificationService notificationService;

    public PollService(
            PollRepository pollRepository,
            VoteRepository voteRepository,
            PollOptionRepository pollOptionRepository,
            UserRepository userRepository,
            TripService tripService,
            UserService userService,
            NotificationService notificationService) {
        this.pollRepository = pollRepository;
        this.voteRepository = voteRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.userRepository = userRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<PollResponse> getPolls(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Long userId = userService.getCurrentUserId();
        return pollRepository.findByTripId(tripId).stream()
                .map(poll -> mapToResponse(poll, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PollResponse getPoll(Long tripId, Long pollId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Poll poll = findPollInTrip(tripId, pollId);
        return mapToResponse(poll, userService.getCurrentUserId());
    }

    @Transactional
    public PollResponse createPoll(Long tripId, CreatePollRequest request) {
        Trip trip = tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        if (request.getDeadline() != null && !request.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Poll deadline must be in the future");
        }
        List<String> options = request.getOptions().stream()
                .map(String::trim)
                .toList();
        long uniqueCount = options.stream()
                .map(option -> option.toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        if (options.stream().anyMatch(String::isBlank) || uniqueCount != options.size()) {
            throw new BadRequestException("Poll options must be non-empty and unique");
        }

        Long userId = userService.getCurrentUserId();
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Poll poll = Poll.builder()
                .trip(trip)
                .createdBy(creator)
                .question(request.getQuestion().trim())
                .pollType(request.getPollType())
                .status(Poll.PollStatus.OPEN)
                .deadline(request.getDeadline())
                .build();
        options.forEach(text -> poll.getOptions().add(PollOption.builder()
                .poll(poll)
                .optionText(text)
                .voteCount(0)
                .build()));
        Poll saved = pollRepository.save(poll);
        notificationService.notifyTripMembers(
                trip,
                userId,
                Notification.NotificationType.POLL_CREATED,
                creator.getName() + " created a poll: " + poll.getQuestion(),
                "/trips/" + tripId + "/polls/" + saved.getId());
        return mapToResponse(saved, userId);
    }

    @Transactional
    public PollResponse castVote(Long tripId, Long pollId, Long optionId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Poll poll = findPollInTrip(tripId, pollId);
        if (poll.getStatus() != Poll.PollStatus.OPEN) {
            throw new BadRequestException("This poll is closed");
        }
        if (poll.getDeadline() != null && !poll.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("This poll has passed its deadline");
        }

        PollOption selectedOption = poll.getOptions().stream()
                .filter(option -> Objects.equals(option.getId(), optionId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Poll option", "id", optionId));
        Long userId = userService.getCurrentUserId();
        Vote vote = voteRepository.findByPollIdAndUserId(pollId, userId)
                .orElseGet(() -> Vote.builder()
                        .poll(poll)
                        .user(userRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId)))
                        .build());
        PollOption previousOption = vote.getSelectedOption();
        if (previousOption == null || !Objects.equals(previousOption.getId(), selectedOption.getId())) {
            if (previousOption != null) {
                previousOption.setVoteCount(Math.max(0, previousOption.getVoteCount() - 1));
                pollOptionRepository.save(previousOption);
            }
            selectedOption.setVoteCount(selectedOption.getVoteCount() + 1);
            pollOptionRepository.save(selectedOption);
            vote.setSelectedOption(selectedOption);
            voteRepository.save(vote);
        }
        return mapToResponse(poll, userId);
    }

    @Transactional
    public PollResponse closePoll(Long tripId, Long pollId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        Poll poll = findPollInTrip(tripId, pollId);
        Long currentUserId = userService.getCurrentUserId();
        if (!Objects.equals(poll.getCreatedBy().getId(), currentUserId)) {
            tripService.validateAdmin(tripId);
        }
        poll.setStatus(Poll.PollStatus.CLOSED);
        return mapToResponse(pollRepository.save(poll), currentUserId);
    }

    private Poll findPollInTrip(Long tripId, Long pollId) {
        return pollRepository.findById(pollId)
                .filter(poll -> Objects.equals(poll.getTrip().getId(), tripId))
                .orElseThrow(() -> new ResourceNotFoundException("Poll", "id", pollId));
    }

    private PollResponse mapToResponse(Poll poll, Long userId) {
        Long selectedOptionId = voteRepository.findByPollIdAndUserId(poll.getId(), userId)
                .map(vote -> vote.getSelectedOption().getId())
                .orElse(null);
        Map<Long, List<PollResponse.VoterResponse>> votersByOptionId = voteRepository
                .findByPollIdWithUsers(poll.getId())
                .stream()
                .collect(Collectors.groupingBy(
                        vote -> vote.getSelectedOption().getId(),
                        Collectors.mapping(vote -> PollResponse.VoterResponse.builder()
                                .userId(vote.getUser().getId())
                                .name(vote.getUser().getName())
                                .build(), Collectors.toList())));
        return PollResponse.builder()
                .id(poll.getId())
                .tripId(poll.getTrip().getId())
                .createdById(poll.getCreatedBy().getId())
                .createdByName(poll.getCreatedBy().getName())
                .question(poll.getQuestion())
                .pollType(poll.getPollType())
                .status(poll.getStatus())
                .deadline(poll.getDeadline())
                .createdAt(poll.getCreatedAt())
                .selectedOptionId(selectedOptionId)
                .options(poll.getOptions().stream()
                        .map(option -> PollResponse.OptionResponse.builder()
                                .id(option.getId())
                                .optionText(option.getOptionText())
                                .voteCount(option.getVoteCount())
                                .voters(votersByOptionId.getOrDefault(option.getId(), List.of()))
                                .build())
                        .collect(Collectors.toList()))
                .build();
    }
}
