package com.tripsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO received FROM the Python FastAPI AI service with conflict analysis.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIConflictResponse {

    private List<DetectedConflict> conflicts;
    private List<SuggestedCompromise> compromises;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DetectedConflict {
        private String type;
        private String description;
        private String severity;
        private List<String> involvedMembers;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SuggestedCompromise {
        private String conflictType;
        private String suggestion;
        private String reasoning;
        private String alternativeOption;
    }
}
