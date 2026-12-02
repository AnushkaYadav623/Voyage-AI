package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for AI-detected group conflicts and suggested compromises.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConflictResponse {

    private Long tripId;
    private Long analysisId;
    private List<Conflict> conflicts;
    private List<Compromise> suggestedCompromises;
    private List<String> generalRecommendations;
    private String disclaimer;
    private String generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Conflict {
        private String type;
        private String description;
        private String severity;
        private List<String> involvedMembers;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Compromise {
        private String conflictType;
        private String suggestion;
        private String reasoning;
        private String alternativeOption;
    }
}
