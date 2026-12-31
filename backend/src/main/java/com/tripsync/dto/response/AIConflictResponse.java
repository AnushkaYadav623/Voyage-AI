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
public class AIConflictResponse {

    private String requestId;
    private String tripId;
    private List<ConflictResolution> resolutions;
    private List<String> generalRecommendations;
    private String disclaimer;
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class ConflictResolution {
        private String conflictId;
        private String category;
        private String analysis;
        private String underlyingReason;
        private List<AlternativeSolution> alternatives;
        private String suggestedFairSolution;
        private String reasoning;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class AlternativeSolution {
        private Integer optionNumber;
        private String title;
        private String description;
        private List<String> advantages;
        private List<String> disadvantages;
        private List<String> satisfiedPreferences;
        private List<String> tradeOffs;
        private List<String> affectedMembers;
    }
}
