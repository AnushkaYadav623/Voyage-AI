package com.tripsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class TravelComparisonResponse {
    private String requestId;
    private Long tripId;
    private String origin;
    private String destination;
    private String currency;
    private Transport transport;
    private List<HotelTier> hotelTiers;
    private List<FoodSpot> topFoodSpots;
    private List<String> assumptions;
    private String disclaimer;
    private String generatedAt;

    @Data
    @Builder
    public static class Transport {
        private PriceRange flightEstimate;
        private PriceRange busEstimate;
        private SearchUrls searchUrls;
    }

    @Data
    @Builder
    public static class PriceRange {
        private Double minimum;
        private Double maximum;
        private String basis;
        private String notes;
    }

    @Data
    @Builder
    public static class SearchUrls {
        private String googleFlights;
        private String skyscanner;
        private String redbus;
    }

    @Data
    @Builder
    public static class HotelTier {
        private String tier;
        private Double minimumPerNight;
        private Double maximumPerNight;
        private String description;
        private String bookingUrl;
        private String agodaUrl;
    }

    @Data
    @Builder
    public static class FoodSpot {
        private String name;
        private String cuisine;
        private String location;
        private Double estimatedPricePerPerson;
        private String whyRecommended;
    }
}
