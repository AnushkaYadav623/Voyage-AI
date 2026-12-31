package com.tripsync.dto.response;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AIItineraryResponse {

    private String requestId;
    private String tripId;
    private String destination;
    private String country;
    private Integer durationDays;
    private List<DayPlan> days;
    private List<AccommodationSuggestion> accommodationSuggestions;
    private BudgetSummary budgetSummary;
    private List<String> planningNotes;
    private List<String> assumptions;
    private String disclaimer;
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class DayPlan {
        private Integer dayNumber;
        private String date;
        private Activity morning;
        private Activity afternoon;
        private Activity evening;
        private Double dailyEstimatedCost;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Activity {
        private String activity;
        private String location;
        private String description;
        private Double estimatedDurationHours;
        private Double estimatedCost;
        private String transportSuggestion;
        private String mealSuggestion;
        private String leisureSuggestion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class AccommodationSuggestion {
        private String type;
        private String description;
        private Double estimatedNightlyCost;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class BudgetSummary {
        private Double totalEstimatedCost;
        private Double perPersonCost;
        private Double accommodationTotal;
        private Double transportTotal;
        private Double foodTotal;
        private Double activityTotal;
        private Double miscellaneousTotal;
        private String budgetStatus;
        private Double budgetDifference;
    }
}
