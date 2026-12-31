package com.tripsync.dto.response;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AITravelComparisonResponse {
    private String requestId;
    private String tripId;
    private String origin;
    private String destination;
    private String currency;
    private FlightBusComparison transport;
    private List<HotelTier> hotelTiers;
    private List<FoodSpot> topFoodSpots;
    private List<String> assumptions;
    private String disclaimer;
    private String generatedAt;

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class FlightBusComparison {
        private PriceRange flightEstimate;
        private PriceRange busEstimate;
        private SearchUrls searchUrls;
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class PriceRange {
        private Double minimum;
        private Double maximum;
        private String basis;
        private String notes;
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class SearchUrls {
        private String googleFlights;
        private String skyscanner;
        private String redbus;
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class HotelTier {
        private String tier;
        private Double minimumPerNight;
        private Double maximumPerNight;
        private String description;
        private String bookingUrl;
        private String agodaUrl;
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class FoodSpot {
        private String name;
        private String cuisine;
        private String location;
        private Double estimatedPricePerPerson;
        private String whyRecommended;
    }
}
