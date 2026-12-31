package com.tripsync.service;

import com.tripsync.entity.Conflict;
import com.tripsync.entity.Poll;
import com.tripsync.entity.PollOption;
import com.tripsync.entity.PollVote;
import com.tripsync.entity.Trip;
import com.tripsync.entity.User;
import com.tripsync.event.TripEventPublisher;
import com.tripsync.dto.request.PollVoteRequest;
import com.tripsync.repository.ConflictRepository;
import com.tripsync.repository.PollOptionRepository;
import com.tripsync.repository.PollRepository;
import com.tripsync.repository.PollVoteRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PollServiceTest {

    @Test
    void closingDestinationPollUpdatesTripAndResolvesLinkedConflict() {
        Trip trip = Trip.builder().id(7L).build();
        Conflict conflict = Conflict.builder().status(Conflict.ConflictStatus.OPEN).build();
        Poll poll = poll(Poll.PollType.DESTINATION, trip, conflict,
                option(10L, "Goa", 3), option(11L, "Jaipur", 1));
        PollService service = serviceWith(poll);

        service.closePoll(poll.getId());

        assertEquals("Goa", trip.getDestination());
        assertEquals(Conflict.ConflictStatus.RESOLVED, conflict.getStatus());
        assertEquals(Poll.PollStatus.CLOSED, poll.getStatus());
    }

    @Test
    void closingBudgetPollUpdatesCanonicalBudget() {
        Trip trip = Trip.builder().id(7L).build();
        Poll poll = poll(Poll.PollType.BUDGET, trip, null,
                option(10L, "25000", 1), option(11L, "40000", 4));

        serviceWith(poll).closePoll(poll.getId());

        assertEquals(new BigDecimal("40000"), trip.getBudget());
    }

    @Test
    void closingDatePollUpdatesCanonicalTripDates() {
        Trip trip = Trip.builder().id(7L).build();
        Poll poll = poll(Poll.PollType.DATE, trip, null,
                option(10L, "2027-01-10 to 2027-01-15", 4),
                option(11L, "2027-02-10 to 2027-02-15", 2));

        serviceWith(poll).closePoll(poll.getId());

        assertEquals(LocalDate.parse("2027-01-10"), trip.getStartDate());
        assertEquals(LocalDate.parse("2027-01-15"), trip.getEndDate());
    }

    @Test
    void votingAgainMovesTheMemberVoteAndAdjustsBothOptionCounts() {
        Trip trip = Trip.builder().id(7L).build();
        PollOption original = option(10L, "Goa", 2);
        PollOption changed = option(11L, "Jaipur", 1);
        Poll poll = poll(Poll.PollType.DESTINATION, trip, null, original, changed);
        User voter = User.builder().id(2L).name("Organizer").build();
        PollVote existingVote = PollVote.builder()
                .poll(poll)
                .option(original)
                .user(voter)
                .build();
        PollService service = serviceWith(poll, existingVote);
        PollVoteRequest request = new PollVoteRequest();
        request.setOptionId(changed.getId());

        service.vote(poll.getId(), request);

        assertEquals(1, original.getVoteCount());
        assertEquals(2, changed.getVoteCount());
        assertEquals(changed, existingVote.getOption());
    }

    private PollService serviceWith(Poll poll) {
        return serviceWith(poll, null);
    }

    private PollService serviceWith(Poll poll, PollVote existingVote) {
        PollRepository polls = mock(PollRepository.class);
        PollOptionRepository options = mock(PollOptionRepository.class);
        PollVoteRepository votes = mock(PollVoteRepository.class);
        ConflictRepository conflicts = mock(ConflictRepository.class);
        TripService trips = mock(TripService.class);
        UserService users = mock(UserService.class);
        TripEventPublisher tripEventPublisher = mock(TripEventPublisher.class);
        User creator = User.builder().id(2L).name("Organizer").build();
        poll.setCreatedBy(creator);
        when(polls.findById(poll.getId())).thenReturn(Optional.of(poll));
        when(polls.save(any(Poll.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(votes.findByPollIdAndUserId(poll.getId(), creator.getId()))
                .thenReturn(Optional.ofNullable(existingVote));
        when(users.getCurrentUserId()).thenReturn(creator.getId());
        return new PollService(polls, options, votes, conflicts, trips, users, tripEventPublisher);
    }

    private Poll poll(Poll.PollType type, Trip trip, Conflict conflict, PollOption... options) {
        Poll poll = Poll.builder()
                .id(1L)
                .trip(trip)
                .conflict(conflict)
                .pollType(type)
                .question("Choose")
                .options(new ArrayList<>(List.of(options)))
                .build();
        poll.getOptions().forEach(option -> option.setPoll(poll));
        return poll;
    }

    private PollOption option(Long id, String text, int votes) {
        return PollOption.builder().id(id).optionText(text).voteCount(votes).build();
    }
}
