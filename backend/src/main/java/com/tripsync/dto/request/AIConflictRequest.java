package com.tripsync.dto.request;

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
public class AIConflictRequest {

    private String tripId;
    private Integer groupSize;
    private String currency;
    private List<Conflict> conflicts;
    private String groupPreferencesSummary;
    private List<String> constraints;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Conflict {
        private String conflictId;
        private String category;
        private String description;
        private List<ConflictMember> members;
        private String severity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class ConflictMember {
        private String memberId;
        private String preference;
        private String details;
        private List<String> foodPreferences;
        private List<String> shoppingPreferences;
        private Boolean needsAloneTime;
    }
}
