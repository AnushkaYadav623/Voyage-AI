package com.tripsync.service;

import com.tripsync.dto.request.CreatePollRequest;
import com.tripsync.dto.request.PollVoteRequest;
import com.tripsync.dto.response.PollResponse;
import com.tripsync.entity.*;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.event.TripEventType;
import com.tripsync.exception.BadRequestException;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.ConflictRepository;
import com.tripsync.repository.PollRepository;
import com.tripsync.repository.PollOptionRepository;
import com.tripsync.repository.PollVoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PollService {

    private static final Pattern DATE_RANGE =
            Pattern.compile("^(\\d{4}-\\d{2}-\\d{2})\\s+to\\s+(\\d{4}-\\d{2}-\\d{2})$", Pattern.CASE_INSENSITIVE);

    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    private final PollVoteRepository pollVoteRepository;
    private final ConflictRepository conflictRepository;
    private final TripService tripService;
    private final UserService userService;
    private final TripEventPublisher tripEventPublisher;

    public PollService(PollRepository pollRepository, PollOptionRepository pollOptionRepository,
                      PollVoteRepository pollVoteRepository, ConflictRepository conflictRepository,
                      TripService tripService, UserService userService,
                      TripEventPublisher tripEventPublisher) {
        this.pollRepository = pollRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.pollVoteRepository = pollVoteRepository;
        this.conflictRepository = conflictRepository;
        this.tripService = tripService;
        this.userService = userService;
        this.tripEventPublisher = tripEventPublisher;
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

    @Transactional
    public PollResponse createPoll(Long tripId, CreatePollRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        if (request.getDeadline() != null && !request.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Poll deadline must be in the future");
        }

        Conflict conflict = null;
        if (request.getConflictId() != null) {
            conflict = conflictRepository.findById(request.getConflictId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Conflict", "id", request.getConflictId()));
            if (!Objects.equals(conflict.getTrip().getId(), tripId)) {
                throw new BadRequestException("Linked conflict must belong to the same trip");
            }
            if (conflict.getStatus() != Conflict.ConflictStatus.OPEN) {
                throw new BadRequestException("Cannot create a poll for a resolved conflict");
            }
        }

        List<String> options = request.getOptions().stream()
                .map(String::trim)
                .toList();
        long distinctOptions = options.stream()
                .map(option -> option.toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        if (distinctOptions != options.size()) {
            throw new BadRequestException("Poll options must be unique");
        }

        User creator = userService.getCurrentUser();
        Poll poll = Poll.builder()
                .trip(trip)
                .createdBy(creator)
                .conflict(conflict)
                .question(request.getQuestion().trim())
                .pollType(request.getPollType())
                .deadline(request.getDeadline())
                .build();
        options.forEach(option -> poll.getOptions().add(PollOption.builder()
                .poll(poll)
                .optionText(option)
                .voteCount(0)
                .build()));
        Poll savedPoll = pollRepository.save(poll);
        tripEventPublisher.publish(tripId, TripEventType.POLL_UPDATED, savedPoll.getId());
        return mapToResponse(savedPoll, creator.getId());
    }

    @Transactional
    public PollResponse vote(Long pollId, PollVoteRequest request) {
        Poll poll = findPollOrThrow(pollId);
        tripService.validateMembership(poll.getTrip().getId());
        if (poll.getStatus() != Poll.PollStatus.OPEN) {
            throw new BadRequestException("Cannot vote on a closed poll");
        }
        if (poll.getDeadline() != null && !poll.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Poll deadline has passed");
        }

        PollOption option = poll.getOptions().stream()
                .filter(candidate -> candidate.getId().equals(request.getOptionId()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Option does not belong to this poll"));
        User currentUser = userService.getCurrentUser();
        PollVote existingVote = pollVoteRepository.findByPollIdAndUserId(pollId, currentUser.getId())
                .orElse(null);
        if (existingVote == null) {
            pollVoteRepository.save(PollVote.builder()
                    .poll(poll)
                    .option(option)
                    .user(currentUser)
                    .build());
            option.setVoteCount((option.getVoteCount() == null ? 0 : option.getVoteCount()) + 1);
        } else if (!existingVote.getOption().getId().equals(option.getId())) {
            PollOption oldOption = existingVote.getOption();
            oldOption.setVoteCount(Math.max(0, oldOption.getVoteCount() == null
                    ? 0 : oldOption.getVoteCount() - 1));
            existingVote.setOption(option);
            option.setVoteCount((option.getVoteCount() == null ? 0 : option.getVoteCount()) + 1);
            pollVoteRepository.save(existingVote);
        }
        pollOptionRepository.saveAll(poll.getOptions());
        tripEventPublisher.publish(poll.getTrip().getId(), TripEventType.POLL_UPDATED, poll.getId());
        return mapToResponse(poll, currentUser.getId());
    }

    @Transactional
    public PollResponse closePoll(Long pollId) {
        Poll poll = findPollOrThrow(pollId);
        tripService.validateMembership(poll.getTrip().getId());
        Long currentUserId = userService.getCurrentUserId();
        if (!poll.getCreatedBy().getId().equals(currentUserId)) {
            tripService.validateAdmin(poll.getTrip().getId());
        }
        if (poll.getStatus() == Poll.PollStatus.CLOSED) {
            return mapToResponse(poll, currentUserId);
        }

        PollOption winner = findWinningOption(poll);
        if (winner != null) {
            applyWinningOption(poll, winner);
        }
        poll.setStatus(Poll.PollStatus.CLOSED);
        if (poll.getConflict() != null) {
            poll.getConflict().setStatus(Conflict.ConflictStatus.RESOLVED);
        }
        Poll savedPoll = pollRepository.save(poll);
        tripEventPublisher.publish(savedPoll.getTrip().getId(), TripEventType.POLL_UPDATED, savedPoll.getId());
        if (savedPoll.getConflict() != null) {
            tripEventPublisher.publish(savedPoll.getTrip().getId(),
                    TripEventType.CONFLICT_UPDATED, savedPoll.getConflict().getId());
        }
        return mapToResponse(savedPoll, currentUserId);
    }

    private Poll findPollOrThrow(Long pollId) {
        return pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException("Poll", "id", pollId));
    }

    private PollOption findWinningOption(Poll poll) {
        List<PollOption> options = poll.getOptions();
        if (options.isEmpty()) return null;
        int highestVoteCount = options.stream()
                .mapToInt(option -> option.getVoteCount() == null ? 0 : option.getVoteCount())
                .max()
                .orElse(0);
        if (highestVoteCount == 0) return null;
        return options.stream()
                .filter(option -> Objects.equals(option.getVoteCount(), highestVoteCount))
                .min(Comparator.comparing(PollOption::getId))
                .orElseThrow();
    }

    private void applyWinningOption(Poll poll, PollOption winner) {
        Trip trip = poll.getTrip();
        switch (poll.getPollType()) {
            case DESTINATION -> trip.setDestination(winner.getOptionText());
            case BUDGET -> {
                try {
                    BigDecimal budget = new BigDecimal(winner.getOptionText());
                    if (budget.signum() <= 0) throw new NumberFormatException();
                    trip.setBudget(budget);
                } catch (NumberFormatException exception) {
                    throw new BadRequestException(
                            "Winning budget option must be a positive number");
                }
            }
            case DATE -> applyWinningDates(trip, winner.getOptionText());
            default -> { }
        }
    }

    private void applyWinningDates(Trip trip, String optionText) {
        Matcher matcher = DATE_RANGE.matcher(optionText.trim());
        if (!matcher.matches()) {
            throw new BadRequestException(
                    "Winning date option must use YYYY-MM-DD to YYYY-MM-DD format");
        }
        try {
            LocalDate startDate = LocalDate.parse(matcher.group(1));
            LocalDate endDate = LocalDate.parse(matcher.group(2));
            if (endDate.isBefore(startDate)) {
                throw new BadRequestException("Winning end date must be on or after the start date");
            }
            trip.setStartDate(startDate);
            trip.setEndDate(endDate);
        } catch (DateTimeParseException exception) {
            throw new BadRequestException("Winning date option contains an invalid date");
        }
    }

    private PollResponse mapToResponse(Poll poll, Long userId) {
        int totalVotes = poll.getOptions().stream()
                .mapToInt(option -> option.getVoteCount() == null ? 0 : option.getVoteCount())
                .sum();
        Long myVoteOptionId = pollVoteRepository.findByPollIdAndUserId(poll.getId(), userId)
                .map(vote -> vote.getOption().getId())
                .orElse(null);
        List<PollResponse.Option> options = poll.getOptions().stream()
                .map(option -> {
                    int votes = option.getVoteCount() == null ? 0 : option.getVoteCount();
                    double percentage = totalVotes == 0 ? 0 : (votes * 100.0) / totalVotes;
                    return PollResponse.Option.builder()
                            .id(option.getId())
                            .optionText(option.getOptionText())
                            .voteCount(votes)
                            .votePercentage(percentage)
                            .build();
                })
                .collect(Collectors.toList());
        return PollResponse.builder()
                .id(poll.getId())
                .tripId(poll.getTrip().getId())
                .conflictId(poll.getConflict() == null ? null : poll.getConflict().getId())
                .question(poll.getQuestion())
                .pollType(poll.getPollType())
                .status(poll.getStatus())
                .deadline(poll.getDeadline())
                .createdAt(poll.getCreatedAt())
                .createdByName(poll.getCreatedBy().getName())
                .myVoteOptionId(myVoteOptionId)
                .options(options)
                .build();
    }
}
