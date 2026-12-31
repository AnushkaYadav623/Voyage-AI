package com.tripsync.service;

import com.tripsync.dto.request.AITravelComparisonRequest;
import com.tripsync.dto.response.AITravelComparisonResponse;
import com.tripsync.dto.response.TravelComparisonResponse;
import com.tripsync.entity.Trip;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TravelComparisonService {

    private final TripService tripService;
    private final AIIntegrationService aiIntegrationService;

    public TravelComparisonService(TripService tripService,
                                   AIIntegrationService aiIntegrationService) {
        this.tripService = tripService;
        this.aiIntegrationService = aiIntegrationService;
    }

    public TravelComparisonResponse compare(Long tripId, String origin) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        String destination = trip.getDestination() == null || trip.getDestination().isBlank()
                ? trip.getName() : trip.getDestination();
        AITravelComparisonResponse comparison = aiIntegrationService.compareTravelOptions(
                AITravelComparisonRequest.builder()
                        .tripId(String.valueOf(tripId))
                        .origin(origin == null || origin.isBlank() ? "Unspecified" : origin.trim())
                        .destination(destination)
                        .departureDate(trip.getStartDate())
                        .returnDate(trip.getEndDate())
                        .travelers(trip.getGroupSize() == null ? 1 : trip.getGroupSize())
                        .currency("INR")
                        .build());
        return mapResponse(tripId, comparison);
    }

    private TravelComparisonResponse mapResponse(Long tripId, AITravelComparisonResponse response) {
        AITravelComparisonResponse.FlightBusComparison transport = response.getTransport();
        return TravelComparisonResponse.builder()
                .requestId(response.getRequestId())
                .tripId(tripId)
                .origin(response.getOrigin())
                .destination(response.getDestination())
                .currency(response.getCurrency())
                .transport(transport == null ? null : TravelComparisonResponse.Transport.builder()
                        .flightEstimate(mapRange(transport.getFlightEstimate()))
                        .busEstimate(mapRange(transport.getBusEstimate()))
                        .searchUrls(transport.getSearchUrls() == null ? null :
                                TravelComparisonResponse.SearchUrls.builder()
                                        .googleFlights(transport.getSearchUrls().getGoogleFlights())
                                        .skyscanner(transport.getSearchUrls().getSkyscanner())
                                        .redbus(transport.getSearchUrls().getRedbus())
                                        .build())
                        .build())
                .hotelTiers(response.getHotelTiers() == null ? List.of()
                        : response.getHotelTiers().stream()
                                .map(hotel -> TravelComparisonResponse.HotelTier.builder()
                                        .tier(hotel.getTier())
                                        .minimumPerNight(hotel.getMinimumPerNight())
                                        .maximumPerNight(hotel.getMaximumPerNight())
                                        .description(hotel.getDescription())
                                        .bookingUrl(hotel.getBookingUrl())
                                        .agodaUrl(hotel.getAgodaUrl())
                                        .build())
                                .toList())
                .topFoodSpots(response.getTopFoodSpots() == null ? List.of()
                        : response.getTopFoodSpots().stream()
                                .map(food -> TravelComparisonResponse.FoodSpot.builder()
                                        .name(food.getName())
                                        .cuisine(food.getCuisine())
                                        .location(food.getLocation())
                                        .estimatedPricePerPerson(food.getEstimatedPricePerPerson())
                                        .whyRecommended(food.getWhyRecommended())
                                        .build())
                                .toList())
                .assumptions(response.getAssumptions())
                .disclaimer(response.getDisclaimer())
                .generatedAt(response.getGeneratedAt())
                .build();
    }

    private TravelComparisonResponse.PriceRange mapRange(
            AITravelComparisonResponse.PriceRange range) {
        if (range == null) return null;
        return TravelComparisonResponse.PriceRange.builder()
                .minimum(range.getMinimum())
                .maximum(range.getMaximum())
                .basis(range.getBasis())
                .notes(range.getNotes())
                .build();
    }
}
