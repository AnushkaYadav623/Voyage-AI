package com.tripsync.service;

import com.tripsync.dto.request.AIRecommendationRequest;
import com.tripsync.dto.response.AIRecommendationResponse;
import com.tripsync.entity.PreferenceDateRange;
import com.tripsync.entity.PreferenceDestination;
import com.tripsync.entity.PreferenceInterest;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripMember;
import com.tripsync.entity.TripPreference;
import com.tripsync.entity.User;
import com.tripsync.repository.DestinationRepository;
import com.tripsync.repository.TripMemberRepository;
import com.tripsync.repository.TripPreferenceRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecommendationServiceTest {

    @Test
    void recommendationRequestIncludesEachMembersDestinationStyleInterestsBudgetAndDates() {
        DestinationRepository destinationRepository = mock(DestinationRepository.class);
        TripMemberRepository tripMemberRepository = mock(TripMemberRepository.class);
        TripPreferenceRepository preferenceRepository = mock(TripPreferenceRepository.class);
        AIIntegrationService aiIntegrationService = mock(AIIntegrationService.class);
        TripService tripService = mock(TripService.class);

        Long tripId = 42L;
        Trip trip = Trip.builder()
                .id(tripId)
                .startDate(LocalDate.of(2027, 4, 1))
                .endDate(LocalDate.of(2027, 4, 7))
                .build();
        TripPreference preference = TripPreference.builder()
                .trip(trip)
                .user(User.builder().name("Avery").build())
                .minBudget(new BigDecimal("20000"))
                .maxBudget(new BigDecimal("40000"))
                .travelPace("RELAXED")
                .foodPreferences("vegetarian")
                .accommodationPreferences("ryokan")
                .transportationPreferences("rail")
                .destinations(List.of(PreferenceDestination.builder()
                        .destinationName("Kyoto")
                        .build()))
                .interests(List.of(PreferenceInterest.builder()
                        .interest("Culture")
                        .build()))
                .dateRanges(List.of(PreferenceDateRange.builder()
                        .startDate(LocalDate.of(2027, 4, 1))
                        .endDate(LocalDate.of(2027, 4, 7))
                        .build()))
                .build();

        when(tripService.findTripOrThrow(tripId)).thenReturn(trip);
        when(tripMemberRepository.findByTripId(tripId)).thenReturn(List.of(new TripMember()));
        when(preferenceRepository.findByTripId(tripId)).thenReturn(List.of(preference));
        when(aiIntegrationService.getRecommendations(any())).thenReturn(
                AIRecommendationResponse.builder().recommendations(List.of()).build());
        doAnswer(invocation -> {
            Iterable<?> destinations = invocation.getArgument(0);
            List<Object> saved = new ArrayList<>();
            destinations.forEach(saved::add);
            return saved;
        }).when(destinationRepository).saveAll(any());

        RecommendationService service = new RecommendationService(
                destinationRepository,
                tripMemberRepository,
                preferenceRepository,
                aiIntegrationService,
                tripService);

        service.generateRecommendations(tripId);

        ArgumentCaptor<AIRecommendationRequest> requestCaptor =
                ArgumentCaptor.forClass(AIRecommendationRequest.class);
        verify(aiIntegrationService).getRecommendations(requestCaptor.capture());
        var memberPreference = requestCaptor.getValue().getMemberPreferences().get(0);
        assertEquals("Avery", memberPreference.getMemberName());
        assertEquals(List.of("Kyoto"), memberPreference.getPreferredDestinations());
        assertEquals("RELAXED", memberPreference.getTravelStyle());
        assertEquals(List.of("Culture"), memberPreference.getInterests());
        assertEquals(new BigDecimal("20000"), memberPreference.getMinBudget());
        assertEquals(new BigDecimal("40000"), memberPreference.getMaxBudget());
        assertEquals(List.of("2027-04-01 to 2027-04-07"), memberPreference.getDateConstraints());
        assertEquals("vegetarian", memberPreference.getFoodPreferences());
        assertEquals("ryokan", memberPreference.getAccommodationPreference());
        assertEquals("rail", memberPreference.getTransportPreference());
    }
}
