package com.tripsync.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIItineraryResponse {
    @JsonProperty("request_id")
    private String requestId;
    @JsonProperty("trip_id")
    private String tripId;
    private String destination;
    private String country;
    @JsonProperty("duration_days")
    private Integer durationDays;
    private List<ItineraryDay> days;
    @JsonProperty("accommodation_suggestions")
    private List<AccommodationSuggestion> accommodationSuggestions;
    @JsonProperty("budget_summary")
    private BudgetSummary budgetSummary;
    @JsonProperty("planning_notes")
    private List<String> planningNotes;
    private List<String> assumptions;
    private String disclaimer;
    @JsonProperty("generated_at")
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ItineraryDay {
        @JsonProperty("day_number")
        private Integer dayNumber;
        private String date;
        private TimeSlotActivity morning;
        private TimeSlotActivity afternoon;
        private TimeSlotActivity evening;
        @JsonProperty("daily_estimated_cost")
        private BigDecimal dailyEstimatedCost;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TimeSlotActivity {
        private String activity;
        private String location;
        private String description;
        @JsonProperty("estimated_duration_hours")
        private Double estimatedDurationHours;
        @JsonProperty("estimated_cost")
        private BigDecimal estimatedCost;
        @JsonProperty("transport_suggestion")
        private String transportSuggestion;
        @JsonProperty("meal_suggestion")
        private String mealSuggestion;
        @JsonProperty("leisure_suggestion")
        private String leisureSuggestion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AccommodationSuggestion {
        private String type;
        private String description;
        @JsonProperty("estimated_nightly_cost")
        private BigDecimal estimatedNightlyCost;
        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BudgetSummary {
        @JsonProperty("total_estimated_cost")
        private BigDecimal totalEstimatedCost;
        @JsonProperty("per_person_cost")
        private BigDecimal perPersonCost;
        @JsonProperty("accommodation_total")
        private BigDecimal accommodationTotal;
        @JsonProperty("transport_total")
        private BigDecimal transportTotal;
        @JsonProperty("food_total")
        private BigDecimal foodTotal;
        @JsonProperty("activity_total")
        private BigDecimal activityTotal;
        @JsonProperty("miscellaneous_total")
        private BigDecimal miscellaneousTotal;
        @JsonProperty("budget_status")
        private String budgetStatus;
        @JsonProperty("budget_difference")
        private BigDecimal budgetDifference;
    }
}
