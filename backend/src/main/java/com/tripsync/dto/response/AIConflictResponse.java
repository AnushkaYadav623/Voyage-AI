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
public class AIConflictResponse {
    @JsonProperty("request_id")
    private String requestId;
    @JsonProperty("trip_id")
    private String tripId;
    private List<ConflictResolution> resolutions;
    @JsonProperty("general_recommendations")
    private List<String> generalRecommendations;
    private String disclaimer;
    @JsonProperty("generated_at")
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConflictResolution {
        @JsonProperty("conflict_id")
        private String conflictId;
        private String category;
        private String analysis;
        @JsonProperty("underlying_reason")
        private String underlyingReason;
        private List<AlternativeSolution> alternatives;
        @JsonProperty("suggested_fair_solution")
        private String suggestedFairSolution;
        private String reasoning;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AlternativeSolution {
        @JsonProperty("option_number")
        private Integer optionNumber;
        private String title;
        private String description;
        private List<String> advantages;
        private List<String> disadvantages;
        @JsonProperty("satisfied_preferences")
        private List<String> satisfiedPreferences;
        @JsonProperty("trade_offs")
        private List<String> tradeOffs;
        @JsonProperty("affected_members")
        private List<String> affectedMembers;
    }
}
