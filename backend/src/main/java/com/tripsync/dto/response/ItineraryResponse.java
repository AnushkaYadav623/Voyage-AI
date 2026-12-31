package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for Itinerary data, including all day-wise activities.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItineraryResponse {

    private Long id;
    private Long tripId;
    private Integer version;
    private String status;
    private BigDecimal totalEstimatedCost;
    private Integer totalDays;
    private String destinationName;
    private String modificationNotes;
    private String generatedBy;
    private List<DayPlanResponse> dayPlans;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DayPlanResponse {
        private Integer dayNumber;
        private String date;
        private List<ActivityResponse> activities;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ActivityResponse {
        private Long id;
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
