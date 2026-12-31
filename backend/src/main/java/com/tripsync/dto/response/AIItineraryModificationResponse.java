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
public class AIItineraryModificationResponse {

    private String requestId;
    private String tripId;
    private List<AIItineraryResponse.DayPlan> modifiedItinerary;
    private List<ModificationChange> changesMade;
    private AIItineraryResponse.BudgetSummary budgetSummary;
    private List<String> newConflicts;
    private List<String> preservedLockedActivities;
    private String disclaimer;
    private List<String> assumptions;
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class ModificationChange {
        private Integer dayNumber;
        private String timeSlot;
        private String originalActivity;
        private String newActivity;
        private String reason;
    }
}
