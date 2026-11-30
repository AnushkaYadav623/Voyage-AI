package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO received FROM the Python FastAPI AI service with generated itinerary.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIItineraryResponse {

    private String destination;
    private Integer totalDays;
    private BigDecimal totalEstimatedCost;
    private List<DayPlan> dayPlans;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DayPlan {
        private Integer dayNumber;
        private String date;
        private List<Activity> activities;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Activity {
        private String timeSlot;
        private String title;
        private String description;
        private String location;
        private BigDecimal estimatedCost;
        private String startTime;
        private String endTime;
        private String foodSuggestion;
        private String transportSuggestion;
        private String notes;
    }
}
