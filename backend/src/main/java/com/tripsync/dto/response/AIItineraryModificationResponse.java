package com.tripsync.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIItineraryModificationResponse {
    @JsonProperty("request_id")
    private String requestId;
    @JsonProperty("trip_id")
    private String tripId;
    @JsonProperty("modified_itinerary")
    private List<AIItineraryResponse.ItineraryDay> modifiedItinerary;
    @JsonProperty("changes_made")
    private List<ModificationChange> changesMade;
    @JsonProperty("budget_summary")
    private AIItineraryResponse.BudgetSummary budgetSummary;
    @JsonProperty("new_conflicts")
    private List<String> newConflicts;
    @JsonProperty("preserved_locked_activities")
    private List<String> preservedLockedActivities;
    private String disclaimer;
    private List<String> assumptions;
    @JsonProperty("generated_at")
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ModificationChange {
        @JsonProperty("day_number")
        private Integer dayNumber;
        @JsonProperty("time_slot")
        private String timeSlot;
        @JsonProperty("original_activity")
        private String originalActivity;
        @JsonProperty("new_activity")
        private String newActivity;
        private String reason;
    }
}
